package com.knowledgegraph.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowledgegraph.common.ResultCode;
import com.knowledgegraph.entity.AnalysisResult;
import com.knowledgegraph.entity.Question;
import com.knowledgegraph.entity.QuestionKnowledgePoint;
import com.knowledgegraph.exception.BusinessException;
import com.knowledgegraph.llm.LlmClient;
import com.knowledgegraph.llm.QuestionParser;
import com.knowledgegraph.mapper.AnalysisResultMapper;
import com.knowledgegraph.mapper.QuestionKnowledgePointMapper;
import com.knowledgegraph.mapper.QuestionMapper;
import com.knowledgegraph.service.QuestionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question> implements QuestionService {

    /**
     * 出题专用 prompt。
     * 注意：不能复用 AnalysisServiceImpl 里"建图谱"的 prompt —— 那会让模型返回
     * knowledge_points 格式，而 QuestionParser 读的是 questions，结果静默解析出 0 道题。
     */
    private static final String SYSTEM_PROMPT = "你是教学出题专家，只输出 JSON，不要任何解释文字。"
            + "格式为：{\"questions\":[{\"title\":\"\",\"content\":\"\",\"type\":\"选择题\","
            + "\"category\":\"概念题\",\"difficulty\":\"中等\",\"level\":\"基础\","
            + "\"answer\":\"\",\"explanation\":\"\",\"points\":10,"
            + "\"knowledge_points\":[{\"id\":\"\",\"weight\":0.9}]}]}。"
            + "type 只能是：选择题/填空题/简答题/编程题/计算题/分析题/综合题；"
            + "category 只能是：概念题/应用题/分析题/综合题/计算题；"
            + "difficulty 只能是：简单/中等/困难；"
            + "level 只能是：基础/进阶/拓展。"
            + "knowledge_points[].id 必须从给定的知识点列表中选择，不得自编。";
    private static final String USER_PROMPT = "以下是该材料的知识点列表，请围绕它们出题：\n";

    private final AnalysisResultMapper analysisResultMapper;
    private final QuestionKnowledgePointMapper questionKnowledgePointMapper;
    private final LlmClient llmClient;
    private final QuestionParser questionParser;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public QuestionServiceImpl(AnalysisResultMapper analysisResultMapper,
                               QuestionKnowledgePointMapper questionKnowledgePointMapper,
                               LlmClient llmClient,
                               QuestionParser questionParser,
                               ObjectMapper objectMapper,
                               TransactionTemplate transactionTemplate) {
        this.analysisResultMapper = analysisResultMapper;
        this.questionKnowledgePointMapper = questionKnowledgePointMapper;
        this.llmClient = llmClient;
        this.questionParser = questionParser;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * 按材料的知识图谱生成题目并落库。
     *
     * 【为什么这里没有 @Transactional】
     * 出题要调大模型，一次网络往返可能 5–30 秒。如果把整个方法包在事务里，
     * 这段时间数据库连接和事务会一直被占着，并发一高连接池就耗尽、还可能持着行锁。
     * 所以事务边界必须缩到"只包含数据库写操作"：调模型放在事务外，落库才进事务。
     *
     * 【为什么用 TransactionTemplate 而不是把私有方法标 @Transactional】
     * 同类内部的方法自调用（this.xxx()）不经过 Spring AOP 代理，
     * 写在私有/同类方法上的 @Transactional 会【静默失效】——不报错，但事务根本没开。
     */
    @Override
    public List<Long> generate(Long materialId, Long creatorId) throws IOException {

        // ===== 事务外：查图谱 + 调模型 + 解析（慢操作，不占事务）=====
        KnowledgeContext ctx = loadKnowledgeContext(materialId);

        String llmJson = llmClient.chat(SYSTEM_PROMPT, USER_PROMPT + ctx.text());

        List<QuestionParser.QuestionDraft> drafts =
                questionParser.parse(llmJson, materialId, creatorId, ctx.knowledgePointIds());

        // 模型跑偏/返回废话时会解析出 0 道题，必须挡住，否则接口静默返回空列表
        if (drafts.isEmpty()) {
            throw new BusinessException(ResultCode.QUESTION_GENERATE_EMPTY);
        }

        // ===== 事务内：只做落库（快操作）=====
        return transactionTemplate.execute(status -> saveDrafts(drafts));
    }

    /**
     * 取该材料最近一次分析结果，展开成两样东西：
     *   1. 给模型看的知识点文本
     *   2. 真实存在的知识点 ID 集合（用于挡住模型编造的 ID）
     */
    private KnowledgeContext loadKnowledgeContext(Long materialId) throws IOException {
        LambdaQueryWrapper<AnalysisResult> aq = new LambdaQueryWrapper<>();
        aq.eq(AnalysisResult::getMaterialId, materialId)
                .orderByDesc(AnalysisResult::getAnalysisTime)
                .last("LIMIT 1");
        List<AnalysisResult> ars = analysisResultMapper.selectList(aq);
        if (ars.isEmpty()) {
            throw new BusinessException(ResultCode.ANALYSIS_NOT_EXIST);
        }

        String graphJson = ars.get(0).getKnowledgeGraph();
        if (graphJson == null || graphJson.isEmpty()) {
            throw new BusinessException(ResultCode.ANALYSIS_NOT_EXIST);
        }

        JsonNode root = objectMapper.readTree(graphJson);
        StringBuilder sb = new StringBuilder();
        Set<String> ids = new LinkedHashSet<>();

        for (JsonNode node : root) {                      // knowledgeGraph 存的是 JSON 数组
            String id = node.path("id").asText();
            if (id.isEmpty()) {
                continue;
            }
            ids.add(id);
            sb.append(id).append(": ").append(node.path("name").asText());
            String desc = node.path("description").asText();
            if (!desc.isEmpty()) {
                sb.append("（").append(desc).append("）");
            }
            sb.append("\n");
        }

        if (ids.isEmpty()) {
            throw new BusinessException(ResultCode.ANALYSIS_NOT_EXIST);
        }
        return new KnowledgeContext(sb.toString(), ids);
    }

    /** 落库：先存题目拿到自增 id，再回填给关联表。调用方保证已开启事务。 */
    private List<Long> saveDrafts(List<QuestionParser.QuestionDraft> drafts) {
        List<Long> ids = new ArrayList<>();
        for (QuestionParser.QuestionDraft draft : drafts) {
            Question question = draft.getQuestion();
            this.save(question);                     // 执行后自增 id 已回填进 question
            ids.add(question.getId());

            for (QuestionKnowledgePoint kp : draft.getKnowledgePoints()) {
                kp.setQuestionId(question.getId());
                questionKnowledgePointMapper.insert(kp);
            }
        }
        return ids;
    }

    @Override
    public List<Question> listByMaterialId(Long materialId) {
        LambdaQueryWrapper<Question> q = new LambdaQueryWrapper<>();
        q.eq(Question::getMaterialId, materialId)
                .orderByDesc(Question::getId);
        return this.list(q);
    }

    /** 图谱展开后的结果：给模型看的文本 + 真实 ID 白名单 */
    private record KnowledgeContext(String text, Set<String> knowledgePointIds) {
    }
}
