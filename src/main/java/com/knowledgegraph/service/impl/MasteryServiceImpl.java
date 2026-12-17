package com.knowledgegraph.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.knowledgegraph.entity.Question;
import com.knowledgegraph.entity.QuestionKnowledgePoint;
import com.knowledgegraph.entity.StudentAnswer;
import com.knowledgegraph.entity.StudentKnowledgeMastery;
import com.knowledgegraph.mapper.QuestionKnowledgePointMapper;
import com.knowledgegraph.mapper.QuestionMapper;
import com.knowledgegraph.mapper.StudentAnswerMapper;
import com.knowledgegraph.mapper.StudentKnowledgeMasteryMapper;
import com.knowledgegraph.service.MasteryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MasteryServiceImpl implements MasteryService {

    private final StudentAnswerMapper answerMapper;
    private final QuestionMapper questionMapper;
    private final QuestionKnowledgePointMapper qkpMapper;
    private final StudentKnowledgeMasteryMapper masteryMapper;

    public MasteryServiceImpl(StudentAnswerMapper answerMapper, QuestionMapper questionMapper,
                              QuestionKnowledgePointMapper qkpMapper, StudentKnowledgeMasteryMapper masteryMapper) {
        this.answerMapper = answerMapper;
        this.questionMapper = questionMapper;
        this.qkpMapper = qkpMapper;
        this.masteryMapper = masteryMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAfterAnswer(Long studentId, Long questionId) {
        // 1. 这题关联哪些知识点
        List<QuestionKnowledgePoint> qkps = qkpMapper.selectList(
                new LambdaQueryWrapper<QuestionKnowledgePoint>().eq(QuestionKnowledgePoint::getQuestionId, questionId));
        if (qkps.isEmpty()) return;

        // 2. 该生该题最新一条作答
        StudentAnswer ans = answerMapper.selectList(new LambdaQueryWrapper<StudentAnswer>()
                        .eq(StudentAnswer::getStudentId, studentId)
                        .eq(StudentAnswer::getQuestionId, questionId)
                        .orderByDesc(StudentAnswer::getAnsweredAt)
                        .last("LIMIT 1"))
                .stream().findFirst().orElse(null);
        if (ans == null) return;

        Question q = questionMapper.selectById(questionId);

        // 3. 对每个关联知识点更新
        for (QuestionKnowledgePoint qkp : qkps) {
            StudentKnowledgeMastery m = masteryMapper.selectOne(new LambdaQueryWrapper<StudentKnowledgeMastery>()
                    .eq(StudentKnowledgeMastery::getStudentId, studentId)
                    .eq(StudentKnowledgeMastery::getKnowledgePointId, qkp.getKnowledgePointId()));

            if (m == null) {
                m = new StudentKnowledgeMastery();
                m.setStudentId(studentId);
                m.setKnowledgePointId(qkp.getKnowledgePointId());
                m.setMaterialId(q.getMaterialId());
                m.setNodeType(nodeTypeFromId(qkp.getKnowledgePointId()));
                m.setCorrectCount(ans.getIsCorrect() ? 1 : 0);
                m.setTotalCount(1);
                m.setMasteryLevel(ans.getIsCorrect() ? BigDecimal.ONE : BigDecimal.ZERO);
            } else {
                int correct = (m.getCorrectCount() == null ? 0 : m.getCorrectCount()) + (ans.getIsCorrect() ? 1 : 0);
                int total = (m.getTotalCount() == null ? 0 : m.getTotalCount()) + 1;
                m.setCorrectCount(correct);
                m.setTotalCount(total);
                m.setMasteryLevel(BigDecimal.valueOf(correct)
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP));
                // 备选 EMA：m.getMasteryLevel().multiply(α).add(scoreRate.multiply(BigDecimal.ONE.subtract(α)))
            }
            m.setLastPracticeAt(LocalDateTime.now());
            m.setUpdatedAt(LocalDateTime.now());
            if (m.getId() == null) masteryMapper.insert(m);
            else masteryMapper.updateById(m);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recompute(Long studentId, String knowledgePointId) {
        // 1. 这个知识点关联哪些题
        List<QuestionKnowledgePoint> qkps = qkpMapper.selectList(
                new LambdaQueryWrapper<QuestionKnowledgePoint>()
                        .eq(QuestionKnowledgePoint::getKnowledgePointId, knowledgePointId));
        if (qkps.isEmpty()) return;
        List<Long> questionIds = qkps.stream()
                .map(QuestionKnowledgePoint::getQuestionId).toList();

        // 2. 该生在这些题上的全部作答
        List<StudentAnswer> answers = answerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswer>()
                        .eq(StudentAnswer::getStudentId, studentId)
                        .in(StudentAnswer::getQuestionId, questionIds));

        // 3. 聚合：total=作答数，correct=判对数量
        int total = answers.size();
        int correct = answers.stream()
                .mapToInt(a -> Boolean.TRUE.equals(a.getIsCorrect()) ? 1 : 0).sum();
        BigDecimal level = (total == 0) ? BigDecimal.ZERO :
                BigDecimal.valueOf(correct).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);

        // 4. 写回：存在则更新，不存在插一条基线
        StudentKnowledgeMastery m = masteryMapper.selectOne(new LambdaQueryWrapper<StudentKnowledgeMastery>()
                .eq(StudentKnowledgeMastery::getStudentId, studentId)
                .eq(StudentKnowledgeMastery::getKnowledgePointId, knowledgePointId));
        if (m == null) {
            m = new StudentKnowledgeMastery();
            m.setStudentId(studentId);
            m.setKnowledgePointId(knowledgePointId);
            m.setNodeType(nodeTypeFromId(knowledgePointId));
            Question firstQ = questionMapper.selectById(questionIds.get(0));
            if (firstQ != null) m.setMaterialId(firstQ.getMaterialId());
        }
        m.setCorrectCount(correct);
        m.setTotalCount(total);
        m.setMasteryLevel(level);
        m.setLastPracticeAt(answers.stream()
                .map(StudentAnswer::getAnsweredAt).max(LocalDateTime::compareTo).orElse(null));
        m.setUpdatedAt(LocalDateTime.now());
        if (m.getId() == null) masteryMapper.insert(m);
        else masteryMapper.updateById(m);
    }

    @Override
    public List<StudentKnowledgeMastery> getByStudent(Long studentId) {
        return masteryMapper.selectList(new LambdaQueryWrapper<StudentKnowledgeMastery>()
                .eq(StudentKnowledgeMastery::getStudentId, studentId)
                .orderByAsc(StudentKnowledgeMastery::getMasteryLevel));
    }

    private String nodeTypeFromId(String id) {
        if (id == null) return "KNOWLEDGE";
        if (id.startsWith("cap_")) return "CAPABILITY";
        if (id.startsWith("goal_")) return "GOAL";
        if (id.startsWith("ide_")) return "IDEOLOGY";
        if (id.startsWith("prob_")) return "PROBLEM";
        return "KNOWLEDGE";
    }
}
