package com.knowledgegraph.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.knowledgegraph.entity.ScorePrediction;
import com.knowledgegraph.entity.StudentAnswer;
import com.knowledgegraph.entity.StudentKnowledgeMastery;
import com.knowledgegraph.llm.LlmClient;
import com.knowledgegraph.mapper.QuestionMapper;
import com.knowledgegraph.mapper.ScorePredictionMapper;
import com.knowledgegraph.mapper.StudentAnswerMapper;
import com.knowledgegraph.mapper.StudentKnowledgeMasteryMapper;
import com.knowledgegraph.service.ScorePredictionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ScorePredictionServiceImpl implements ScorePredictionService {

    private final StudentKnowledgeMasteryMapper masteryMapper;
    private final StudentAnswerMapper answerMapper;
    private final QuestionMapper questionMapper;
    private final ScorePredictionMapper predictionMapper;
    private final LlmClient llmClient;

    public ScorePredictionServiceImpl(StudentKnowledgeMasteryMapper masteryMapper,
                                      StudentAnswerMapper answerMapper,
                                      QuestionMapper questionMapper,
                                      ScorePredictionMapper predictionMapper,
                                      LlmClient llmClient) {
        this.masteryMapper = masteryMapper;
        this.answerMapper = answerMapper;
        this.questionMapper = questionMapper;
        this.predictionMapper = predictionMapper;
        this.llmClient = llmClient;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScorePrediction predict(Long studentId) {
        List<StudentKnowledgeMastery> masteries = masteryMapper.selectList(
                new LambdaQueryWrapper<StudentKnowledgeMastery>().eq(StudentKnowledgeMastery::getStudentId, studentId));
        BigDecimal avgMastery = BigDecimal.ZERO;
        if (!masteries.isEmpty()) {
            BigDecimal sum = masteries.stream()
                    .map(m -> m.getMasteryLevel() == null ? BigDecimal.ZERO : m.getMasteryLevel())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            avgMastery = sum.divide(BigDecimal.valueOf(masteries.size()), 2, RoundingMode.HALF_UP);
        }

        List<StudentAnswer> answers = answerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswer>().eq(StudentAnswer::getStudentId, studentId));
        int total = answers.size();
        int correct = answers.stream().mapToInt(a -> Boolean.TRUE.equals(a.getIsCorrect()) ? 1 : 0).sum();
        BigDecimal correctRate = (total == 0) ? BigDecimal.ZERO :
                BigDecimal.valueOf(correct).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        BigDecimal baseScore = BigDecimal.ZERO;
        if (total > 0) {
            BigDecimal scoreSum = answers.stream()
                    .map(a -> a.getScore() == null ? BigDecimal.ZERO : a.getScore())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            baseScore = scoreSum.divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        }

        long answeredDistinct = answers.stream().map(StudentAnswer::getQuestionId).distinct().count();
        long totalQuestions = questionMapper.selectCount(new LambdaQueryWrapper<>());
        BigDecimal coverageRate = (totalQuestions == 0) ? BigDecimal.ZERO :
                BigDecimal.valueOf(answeredDistinct)
                        .divide(BigDecimal.valueOf(totalQuestions), 2, RoundingMode.HALF_UP);

        BigDecimal weighted = avgMastery.multiply(new BigDecimal("0.5"))
                .add(correctRate.multiply(new BigDecimal("0.3")))
                .add(coverageRate.multiply(new BigDecimal("0.2")));
        BigDecimal predictedScore = weighted.multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
        if (predictedScore.compareTo(BigDecimal.ZERO) < 0) predictedScore = BigDecimal.ZERO;
        if (predictedScore.compareTo(BigDecimal.valueOf(100)) > 0) predictedScore = BigDecimal.valueOf(100);

        String analysisText;
        try {
            analysisText = llmClient.chat(buildSystem(),
                    buildUser(avgMastery, correctRate, coverageRate, baseScore, predictedScore));
        } catch (Exception e) {
            analysisText = "该生平均掌握度" + avgMastery + "，正确率" + correctRate
                    + "，知识点覆盖率" + coverageRate + "，预测成绩" + predictedScore + "分。";
        }

        ScorePrediction sp = new ScorePrediction();
        sp.setStudentId(studentId);
        sp.setAvgMastery(avgMastery);
        sp.setCorrectRate(correctRate);
        sp.setCoverageRate(coverageRate);
        sp.setBaseScore(baseScore);
        sp.setPredictedScore(predictedScore);
        sp.setAnalysisText(analysisText);
        sp.setCreatedAt(LocalDateTime.now());
        predictionMapper.insert(sp);
        return sp;
    }

    @Override
    public ScorePrediction getLatest(Long studentId) {
        return predictionMapper.selectOne(new LambdaQueryWrapper<ScorePrediction>()
                .eq(ScorePrediction::getStudentId, studentId)
                .orderByDesc(ScorePrediction::getCreatedAt)
                .last("LIMIT 1"));
    }

    private String buildSystem() {
        return "你是学情分析助手，请基于给定的量化指标，用简洁中文写一段学生学习情况分析报告，"
                + "指出优势与薄弱点，并给出学习建议。不要用 markdown，纯文本，200字以内。";
    }

    private String buildUser(BigDecimal avgMastery, BigDecimal correctRate,
                            BigDecimal coverageRate, BigDecimal baseScore, BigDecimal predictedScore) {
        return "学生学情指标：平均掌握度=" + avgMastery + "，答题正确率=" + correctRate
                + "，知识点覆盖率=" + coverageRate + "，历史平均分=" + baseScore
                + "，预测成绩=" + predictedScore + "（百分制）。请给出分析报告。";
    }
}
