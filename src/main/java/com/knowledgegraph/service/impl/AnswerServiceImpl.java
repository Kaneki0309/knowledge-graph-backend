package com.knowledgegraph.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.knowledgegraph.entity.Question;
import com.knowledgegraph.entity.StudentAnswer;
import com.knowledgegraph.llm.GradingParser;
import com.knowledgegraph.llm.LlmClient;
import com.knowledgegraph.mapper.QuestionMapper;
import com.knowledgegraph.mapper.StudentAnswerMapper;
import com.knowledgegraph.service.AnswerService;
import com.knowledgegraph.service.MasteryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnswerServiceImpl implements AnswerService {

    private final StudentAnswerMapper answerMapper;
    private final QuestionMapper questionMapper;
    private final LlmClient llmClient;
    private final GradingParser gradingParser;
    private final MasteryService masteryService;

    public AnswerServiceImpl(StudentAnswerMapper answerMapper, QuestionMapper questionMapper,
                             LlmClient llmClient, GradingParser gradingParser, MasteryService masteryService) {
        this.answerMapper = answerMapper;
        this.questionMapper = questionMapper;
        this.llmClient = llmClient;
        this.gradingParser = gradingParser;
        this.masteryService = masteryService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudentAnswer submit(Long studentId, Long questionId, String answer, Integer timeSpent) {
        // 1. 查题：points 是标准答案上限，answer 字段就是标准答案
        Question question = questionMapper.selectById(questionId);
        BigDecimal maxScore = BigDecimal.valueOf(question.getPoints()); // Integer → BigDecimal
        String standardAnswer = question.getAnswer();

        // 2. 拼 prompt（system 定角色，user 给题目+标准答案+学生作答+满分）
        String llmJson = llmClient.chat(buildSystem(), buildUser(question, standardAnswer, answer, maxScore));

        // 3. 解析 + 钳制
        StudentAnswer sa;
        try {
            sa = gradingParser.parse(llmJson, maxScore);
        } catch (Exception e) {
            throw new RuntimeException("批改结果解析失败", e);
        }

        // 4. attempt_count：已有次数 + 1
        Long count = answerMapper.selectCount(new LambdaQueryWrapper<StudentAnswer>()
                .eq(StudentAnswer::getStudentId, studentId)
                .eq(StudentAnswer::getQuestionId, questionId));
        sa.setAttemptCount(count.intValue() + 1);

        // 5. 补全并落库
        sa.setStudentId(studentId);
        sa.setQuestionId(questionId);
        sa.setAnswer(answer);
        sa.setTimeSpent(timeSpent);
        sa.setAnsweredAt(LocalDateTime.now());
        answerMapper.insert(sa);

        // 6. M6 钩子：作答落库后实时更新该生相关知识点掌握度（同事务，批改失败则整体回滚）
        masteryService.updateAfterAnswer(studentId, questionId);

        return sa;
    }

    @Override
    public List<StudentAnswer> listByQuestion(Long questionId) {
        return answerMapper.selectList(new LambdaQueryWrapper<StudentAnswer>()
                .eq(StudentAnswer::getQuestionId, questionId)
                .orderByDesc(StudentAnswer::getAnsweredAt));
    }

    private String buildSystem() { /* TODO：告诉模型"你只返回 JSON，字段含 score/is_correct/feedback..." */ return ""; }
    private String buildUser(Question q, String std, String stu, BigDecimal max) { /* TODO：拼成清晰文本 */ return ""; }
}
