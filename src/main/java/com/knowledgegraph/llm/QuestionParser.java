package com.knowledgegraph.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowledgegraph.entity.Question;
import com.knowledgegraph.entity.QuestionKnowledgePoint;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 把大模型返回的出题 JSON 解析成【题目 + 知识点关联】的草稿列表（不落库，由 Service 负责 insert）。
 *
 * 关键点：questions 表的 type/category/difficulty/level 是【中文枚举】，
 * 模型很容易返回 "CHOICE"、"中等难度" 这类非法值，直接入库会报 Data truncated，
 * 所以这里统一做白名单校验 + 兜底。
 */
@Component
public class QuestionParser {

    private static final Set<String> VALID_TYPE =
            Set.of("选择题", "填空题", "简答题", "编程题", "计算题", "分析题", "综合题");
    private static final Set<String> VALID_CATEGORY =
            Set.of("概念题", "应用题", "分析题", "综合题", "计算题");
    private static final Set<String> VALID_DIFFICULTY =
            Set.of("简单", "中等", "困难");
    private static final Set<String> VALID_LEVEL =
            Set.of("基础", "进阶", "拓展");

    private static final BigDecimal MAX_WEIGHT = new BigDecimal("1.00");
    private static final BigDecimal MIN_WEIGHT = new BigDecimal("0.00");

    private final ObjectMapper objectMapper;

    public QuestionParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * @param llmJson                大模型返回的原始字符串（可能带 ```json 围栏）
     * @param materialId             所属材料
     * @param creatorId              创建人（来自 token 的 userId）
     * @param validKnowledgePointIds 该材料图谱里【真实存在】的知识点 ID 集合。
     *                               prompt 里写了"不得自编"，但那只是请求不是保证，
     *                               模型仍可能编出 kp_94_999，必须在这里挡住，
     *                               否则脏 ID 会进 question_knowledge_points 表。
     */
    public List<QuestionDraft> parse(String llmJson, Long materialId, Long creatorId,
                                     Set<String> validKnowledgePointIds) throws JsonProcessingException {
        List<QuestionDraft> drafts = new ArrayList<>();

        // 1. 剥围栏并解析
        String clean = llmJson.replace("```json", "").replace("```", "").trim();
        JsonNode root = objectMapper.readTree(clean);

        // 2. 逐题组装
        for (JsonNode q : root.path("questions")) {
            Question question = new Question();
            question.setTitle(q.path("title").asText());
            question.setContent(q.path("content").asText());
            // 中文枚举白名单校验，非法值兜底，避免入库报 Data truncated
            question.setType(pickValid(q.path("type").asText(), VALID_TYPE, "选择题"));
            question.setCategory(pickValid(q.path("category").asText(), VALID_CATEGORY, "概念题"));
            question.setDifficulty(pickValid(q.path("difficulty").asText(), VALID_DIFFICULTY, "中等"));
            question.setLevel(pickValid(q.path("level").asText(), VALID_LEVEL, "基础"));
            question.setAnswer(q.path("answer").asText());
            question.setExplanation(q.path("explanation").asText());
            question.setPoints(q.path("points").asInt(10));

            // 评分字段：模型没给就留 null（走数据库默认）
            if (!q.path("difficulty_score").isMissingNode()) {
                question.setDifficultyScore(q.path("difficulty_score").decimalValue());
            }
            if (!q.path("importance").isMissingNode()) {
                question.setImportance(q.path("importance").decimalValue());
            }
            if (!q.path("mastery_threshold").isMissingNode()) {
                question.setMasteryThreshold(q.path("mastery_threshold").decimalValue());
            }

            question.setMaterialId(materialId);
            question.setCreatorId(creatorId);
            question.setSource("AI_GENERATED");
            question.setStatus("PUBLISHED");

            // 3. 该题关联的知识点（questionId 等 Service 存完题目后回填）
            List<QuestionKnowledgePoint> kps = new ArrayList<>();
            for (JsonNode kp : q.path("knowledge_points")) {
                String kpId = kp.path("id").asText();
                if (kpId.isEmpty()) {
                    continue;   // 空的知识点直接跳过，不存脏数据
                }
                if (validKnowledgePointIds != null && !validKnowledgePointIds.contains(kpId)) {
                    continue;   // 模型编造的 ID，丢弃
                }
                QuestionKnowledgePoint link = new QuestionKnowledgePoint();
                link.setKnowledgePointId(kpId);
                link.setWeight(clampWeight(kp.path("weight")));
                kps.add(link);
            }

            QuestionDraft draft = new QuestionDraft();
            draft.setQuestion(question);
            draft.setKnowledgePoints(kps);
            drafts.add(draft);
        }

        return drafts;
    }

    /** 值不在白名单里就用兜底值 */
    private String pickValid(String value, Set<String> valid, String fallback) {
        return valid.contains(value) ? value : fallback;
    }

    /** weight 是 decimal(3,2)，参考数据取值区间 0~1，超范围会入库失败，这里做钳制 */
    private BigDecimal clampWeight(JsonNode node) {
        if (node.isMissingNode()) {
            return MAX_WEIGHT;                    // 没给权重默认 1.00
        }
        BigDecimal w = node.decimalValue();
        if (w.compareTo(MIN_WEIGHT) < 0) {
            return MIN_WEIGHT;
        }
        return w.compareTo(MAX_WEIGHT) > 0 ? MAX_WEIGHT : w;
    }

    /** 一道题 + 它关联的若干知识点（questionId 尚未回填） */
    public static class QuestionDraft {
        private Question question;
        private List<QuestionKnowledgePoint> knowledgePoints = new ArrayList<>();

        public Question getQuestion() {
            return question;
        }

        public void setQuestion(Question question) {
            this.question = question;
        }

        public List<QuestionKnowledgePoint> getKnowledgePoints() {
            return knowledgePoints;
        }

        public void setKnowledgePoints(List<QuestionKnowledgePoint> knowledgePoints) {
            this.knowledgePoints = knowledgePoints;
        }
    }
}
