package com.knowledgegraph.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowledgegraph.common.ResultCode;
import com.knowledgegraph.entity.Question;
import com.knowledgegraph.entity.QuestionKnowledgePoint;
import com.knowledgegraph.entity.QuestionRecommendation;
import com.knowledgegraph.entity.StudentKnowledgeMastery;
import com.knowledgegraph.exception.BusinessException;
import com.knowledgegraph.llm.AgentLoop;
import com.knowledgegraph.llm.ToolRegistry;
import com.knowledgegraph.mapper.QuestionKnowledgePointMapper;
import com.knowledgegraph.mapper.QuestionMapper;
import com.knowledgegraph.mapper.QuestionRecommendationMapper;
import com.knowledgegraph.mapper.StudentKnowledgeMasteryMapper;
import com.knowledgegraph.service.RecommendService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 推荐服务 —— 这是项目里【真正用 Agent 的地方】。
 *
 * 为什么推荐适合 Agent 而出题不适合：
 *   出题：步骤完全确定（查图谱 → 出题 → 存库），用 Workflow 更好（可控、可测、省钱）。
 *   推荐：路径依赖数据 —— 学生可能没有薄弱点、薄弱点下可能没有候选题、
 *         题目多的时候要先选哪几道……这些事先不知道，需要模型临场决定，所以用 Agent。
 *
 * 架构话术（面试可讲）：同一个项目里，确定性的链路用 Workflow，依赖数据的链路用 Agent。
 */
@Service
public class RecommendServiceImpl implements RecommendService {

    private static final Logger log = LoggerFactory.getLogger(RecommendServiceImpl.class);

    /** 掌握度低于这个值算薄弱 */
    private static final BigDecimal WEAK_THRESHOLD = new BigDecimal("0.60");
    private static final int DEFAULT_WEAK_LIMIT = 5;
    private static final int MAX_WEAK_LIMIT = 20;
    private static final int MAX_REASON_LENGTH = 500;      // recommendation_reason 是 varchar(500)

    private static final String SYSTEM_PROMPT = """
            你是教学推荐助手。你可以调用工具查询数据，并且必须真正调用 saveRecommendation 把推荐存进系统。
            规则：
            1. 先调用 getWeakKnowledgePoints 找出该学生的薄弱知识点，不要凭猜测。
            2. 对薄弱知识点调用 searchQuestions 找候选题。
            3. 优先选择掌握度最低的知识点对应的题目，逐题调用 saveRecommendation 保存。
            4. 只能使用工具返回的真实数据，不得编造知识点 ID 或题目 ID。
            5. 保存完成后，用一段中文总结推荐了哪些题、以及推荐理由。""";

    private final AgentLoop agentLoop;
    private final ObjectMapper mapper;
    private final StudentKnowledgeMasteryMapper masteryMapper;
    private final QuestionKnowledgePointMapper questionKnowledgePointMapper;
    private final QuestionMapper questionMapper;
    private final QuestionRecommendationMapper recommendationMapper;

    public RecommendServiceImpl(AgentLoop agentLoop,
                                ObjectMapper mapper,
                                StudentKnowledgeMasteryMapper masteryMapper,
                                QuestionKnowledgePointMapper questionKnowledgePointMapper,
                                QuestionMapper questionMapper,
                                QuestionRecommendationMapper recommendationMapper) {
        this.agentLoop = agentLoop;
        this.mapper = mapper;
        this.masteryMapper = masteryMapper;
        this.questionKnowledgePointMapper = questionKnowledgePointMapper;
        this.questionMapper = questionMapper;
        this.recommendationMapper = recommendationMapper;
    }

    @Override
    public String recommend(Long studentId, Long materialId) {
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        messages.add(Map.of("role", "user", "content",
                "请为当前学生推荐 3 道题。材料 ID = " + materialId + "。"));

        String answer = agentLoop.run(messages, buildRegistry(studentId, materialId));

        log.info("推荐完成 studentId={} materialId={} 累积消息数={}", studentId, materialId, messages.size());

        if (answer == null || answer.isBlank()) {
            throw new BusinessException(ResultCode.RECOMMEND_FAILED);
        }
        return answer;
    }

    @Override
    public List<QuestionRecommendation> listByStudentId(Long studentId) {
        LambdaQueryWrapper<QuestionRecommendation> q = new LambdaQueryWrapper<>();
        q.eq(QuestionRecommendation::getStudentId, studentId)
                .orderByDesc(QuestionRecommendation::getPriorityScore)
                .orderByDesc(QuestionRecommendation::getId);
        return recommendationMapper.selectList(q);
    }

    // ==================== 工具定义 ====================

    /**
     * 三个工具。
     *
     * ⚠️ 关键设计：studentId / materialId 是通过【闭包】绑进来的，不作为工具参数暴露。
     * 因为这两个值服务端已经从 token 和 URL 路径知道了。交给模型填只会多一个
     * 被编造或被越权利用的机会（比如模型给你推荐到别的学生名下）。
     *
     * 原则：服务端已知的、不该由模型决定的东西，不要做成工具参数。
     */
    private ToolRegistry buildRegistry(Long studentId, Long materialId) {
        return new ToolRegistry()
                .register("getWeakKnowledgePoints",
                        "查询当前学生在指定材料下掌握度偏低的薄弱知识点，按掌握度从低到高返回。"
                                + "推荐题目之前必须先调用本工具。",
                        objectSchema(
                                Map.of("limit", prop("integer", "最多返回几个薄弱点，默认 5，最大 20")),
                                List.of()),
                        args -> toJson(findWeakPoints(studentId, materialId, parseLimit(args))))

                .register("searchQuestions",
                        "按知识点 ID 搜索该材料下已生成的候选题，返回题目 ID、标题、题型、难度。",
                        objectSchema(
                                Map.of("knowledgePointId",
                                        prop("string", "知识点 ID，必须来自 getWeakKnowledgePoints 的返回")),
                                List.of("knowledgePointId")),
                        args -> toJson(searchQuestions(materialId, requiredArg(args, "knowledgePointId"))))

                .register("saveRecommendation",
                        "把一条「学生-题目」推荐关系存入系统。每推荐一道题调用一次。",
                        objectSchema(
                                Map.of("questionId", prop("integer", "题目 ID，必须来自 searchQuestions 的返回"),
                                        "reason", prop("string", "推荐理由，一句话说明为什么推荐这道题"),
                                        "priorityScore", prop("number", "推荐优先级，0 到 1 之间")),
                                List.of("questionId", "reason")),
                        args -> saveRecommendation(studentId, args));
    }

    // ==================== 工具实现 ====================

    private List<Map<String, Object>> findWeakPoints(Long studentId, Long materialId, int limit) {
        LambdaQueryWrapper<StudentKnowledgeMastery> q = new LambdaQueryWrapper<>();
        q.eq(StudentKnowledgeMastery::getStudentId, studentId)
                .eq(StudentKnowledgeMastery::getMaterialId, materialId)
                .isNotNull(StudentKnowledgeMastery::getMasteryLevel)
                .lt(StudentKnowledgeMastery::getMasteryLevel, WEAK_THRESHOLD)
                .orderByAsc(StudentKnowledgeMastery::getMasteryLevel)
                .last("LIMIT " + limit);          // limit 已被钳制在 1~20，无注入风险

        // 只返回模型需要的 3 个字段。把整个实体序列化出去会白白撑大上下文。
        List<Map<String, Object>> out = new ArrayList<>();
        for (StudentKnowledgeMastery m : masteryMapper.selectList(q)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("knowledgePointId", m.getKnowledgePointId());
            item.put("masteryLevel", m.getMasteryLevel());
            item.put("nodeType", m.getNodeType());
            out.add(item);
        }
        return out;
    }

    private List<Map<String, Object>> searchQuestions(Long materialId, String knowledgePointId) {
        LambdaQueryWrapper<QuestionKnowledgePoint> linkQuery = new LambdaQueryWrapper<>();
        linkQuery.eq(QuestionKnowledgePoint::getKnowledgePointId, knowledgePointId);

        List<Long> questionIds = questionKnowledgePointMapper.selectList(linkQuery).stream()
                .map(QuestionKnowledgePoint::getQuestionId)
                .distinct()
                .toList();
        if (questionIds.isEmpty()) {
            return List.of();
        }

        LambdaQueryWrapper<Question> q = new LambdaQueryWrapper<>();
        q.in(Question::getId, questionIds)
                .eq(Question::getMaterialId, materialId);

        List<Map<String, Object>> out = new ArrayList<>();
        for (Question item : questionMapper.selectList(q)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("questionId", item.getId());
            row.put("title", item.getTitle());
            row.put("type", item.getType());
            row.put("difficulty", item.getDifficulty());
            // 刻意不返回 answer / explanation：模型选题不需要答案，返回了纯属浪费 token
            out.add(row);
        }
        return out;
    }

    private String saveRecommendation(Long studentId, String argsJson) {
        JsonNode args = readArgs(argsJson);

        long questionId = args.path("questionId").asLong(0L);
        // 挡住模型编造的题目 ID。prompt 里写了"不得编造"，但那只是请求，不是保证。
        if (questionId <= 0 || questionMapper.selectById(questionId) == null) {
            return "{\"error\":\"题目不存在，questionId=" + questionId + "\"}";
        }

        String reason = args.path("reason").asText("");
        if (reason.length() > MAX_REASON_LENGTH) {
            reason = reason.substring(0, MAX_REASON_LENGTH);   // 超长会 Data too long
        }

        QuestionRecommendation entity = new QuestionRecommendation();
        entity.setStudentId(studentId);
        entity.setQuestionId(questionId);
        entity.setRecommendationReason(reason);
        entity.setPriorityScore(clampScore(args.path("priorityScore")));
        entity.setCompleted(false);

        recommendationMapper.insert(entity);

        return "{\"id\":" + entity.getId() + ",\"questionId\":" + questionId + ",\"saved\":true}";
    }

    // ==================== 参数解析与小工具 ====================

    /** 把模型给的字符串参数解析成 JsonNode。非法 JSON 抛异常，由 ToolRegistry 捕获后回灌给模型纠正 */
    private JsonNode readArgs(String argsJson) {
        try {
            if (argsJson == null || argsJson.isBlank()) {
                return mapper.createObjectNode();
            }
            return mapper.readTree(argsJson);
        } catch (Exception e) {
            throw new IllegalArgumentException("工具参数不是合法 JSON：" + argsJson);
        }
    }

    private String requiredArg(String argsJson, String key) {
        String value = readArgs(argsJson).path(key).asText("");
        if (value.isEmpty()) {
            throw new IllegalArgumentException("缺少必填参数：" + key);
        }
        return value;
    }

    /** 钳制上限：模型可能张口要 1000 条，那会把上下文撑爆 */
    private int parseLimit(String argsJson) {
        int limit = readArgs(argsJson).path("limit").asInt(DEFAULT_WEAK_LIMIT);
        return Math.max(1, Math.min(limit, MAX_WEAK_LIMIT));
    }

    /** priority_score 是 decimal(3,2)，钳到 0~1；模型没给就默认 0.5 */
    private BigDecimal clampScore(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) {
            return new BigDecimal("0.50");
        }
        BigDecimal value = node.decimalValue();
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        return value.compareTo(BigDecimal.ONE) > 0 ? BigDecimal.ONE : value;
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("工具结果序列化失败：" + e.getMessage(), e);
        }
    }

    private Map<String, Object> objectSchema(Map<String, ?> properties, List<String> required) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", new LinkedHashMap<>(properties));
        schema.put("required", required);
        return schema;
    }

    private Map<String, Object> prop(String type, String description) {
        Map<String, Object> property = new LinkedHashMap<>();
        property.put("type", type);
        property.put("description", description);
        return property;
    }
}
