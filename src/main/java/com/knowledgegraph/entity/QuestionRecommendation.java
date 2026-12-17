package com.knowledgegraph.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 推荐表 question_recommendations
 *
 * 注意字段命名：数据库列是 is_completed，Java 字段刻意不叫 isCompleted。
 * 因为 Boolean 类型的 isXxx 字段容易和 Lombok/JavaBean 的 isXxx() getter 撞名，
 * MyBatis-Plus 推导列名时会出岔子。叫 completed + 显式 @TableField 最不容易踩坑。
 */
@TableName("question_recommendations")
public class QuestionRecommendation {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("student_id")
    private Long studentId;

    @TableField("question_id")
    private Long questionId;

    @TableField("recommendation_reason")
    private String recommendationReason;      // varchar(500)，写入前要截断

    @TableField("priority_score")
    private BigDecimal priorityScore;         // decimal(3,2)，取值 0~1

    @TableField("is_completed")
    private Boolean completed;

    @TableField("recommended_at")
    private LocalDateTime recommendedAt;      // 数据库默认 CURRENT_TIMESTAMP

    @TableField("completed_at")
    private LocalDateTime completedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    public String getRecommendationReason() {
        return recommendationReason;
    }

    public void setRecommendationReason(String recommendationReason) {
        this.recommendationReason = recommendationReason;
    }

    public BigDecimal getPriorityScore() {
        return priorityScore;
    }

    public void setPriorityScore(BigDecimal priorityScore) {
        this.priorityScore = priorityScore;
    }

    public Boolean getCompleted() {
        return completed;
    }

    public void setCompleted(Boolean completed) {
        this.completed = completed;
    }

    public LocalDateTime getRecommendedAt() {
        return recommendedAt;
    }

    public void setRecommendedAt(LocalDateTime recommendedAt) {
        this.recommendedAt = recommendedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}
