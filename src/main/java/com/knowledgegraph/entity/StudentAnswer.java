package com.knowledgegraph.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生作答表 student_answers
 *
 * 注意两点：
 * 1. grading_method 是【英文】枚举 MANUAL/AUTO/AI（不像 questions 表那几个是中文）
 * 2. score / ai_score 的上限是对应题目的 question.points，不是 100
 *    （例如题目 points=25，满分答案可能只给 15.00），由 Service 负责钳制
 */
@TableName("student_answers")
public class StudentAnswer {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学生作答内容 */
    private String answer;

    @TableField("answered_at")
    private LocalDateTime answeredAt;

    /** 第几次尝试（同一学生同一题逐次 +1） */
    @TableField("attempt_count")
    private Integer attemptCount;

    /** 总体反馈 */
    private String feedback;

    @TableField("is_correct")
    private Boolean isCorrect;

    /** 最终得分，上限 = question.points */
    private BigDecimal score;

    @TableField("student_id")
    private Long studentId;

    @TableField("time_spent")
    private Integer timeSpent;

    @TableField("question_id")
    private Long questionId;

    /** AI 给出的分数 */
    @TableField("ai_score")
    private BigDecimal aiScore;

    @TableField("detailed_feedback")
    private String detailedFeedback;

    /** MANUAL / AUTO / AI */
    @TableField("grading_method")
    private String gradingMethod;

    /** 答对的要点，存 JSON 数组字符串，如 ["要点一","要点二"] */
    @TableField("key_points")
    private String keyPoints;

    /** 改进建议，存 JSON 数组字符串 */
    private String suggestions;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public LocalDateTime getAnsweredAt() {
        return answeredAt;
    }

    public void setAnsweredAt(LocalDateTime answeredAt) {
        this.answeredAt = answeredAt;
    }

    public Integer getAttemptCount() {
        return attemptCount;
    }

    public void setAttemptCount(Integer attemptCount) {
        this.attemptCount = attemptCount;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public Boolean getIsCorrect() {
        return isCorrect;
    }

    public void setIsCorrect(Boolean isCorrect) {
        this.isCorrect = isCorrect;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Integer getTimeSpent() {
        return timeSpent;
    }

    public void setTimeSpent(Integer timeSpent) {
        this.timeSpent = timeSpent;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    public BigDecimal getAiScore() {
        return aiScore;
    }

    public void setAiScore(BigDecimal aiScore) {
        this.aiScore = aiScore;
    }

    public String getDetailedFeedback() {
        return detailedFeedback;
    }

    public void setDetailedFeedback(String detailedFeedback) {
        this.detailedFeedback = detailedFeedback;
    }

    public String getGradingMethod() {
        return gradingMethod;
    }

    public void setGradingMethod(String gradingMethod) {
        this.gradingMethod = gradingMethod;
    }

    public String getKeyPoints() {
        return keyPoints;
    }

    public void setKeyPoints(String keyPoints) {
        this.keyPoints = keyPoints;
    }

    public String getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(String suggestions) {
        this.suggestions = suggestions;
    }
}
