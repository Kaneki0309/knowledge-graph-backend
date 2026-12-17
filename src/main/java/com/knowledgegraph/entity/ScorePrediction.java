package com.knowledgegraph.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("score_predictions")
public class ScorePrediction {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("analysis_text")
    private String analysisText;

    @TableField("avg_mastery")
    private BigDecimal avgMastery;

    @TableField("base_score")
    private BigDecimal baseScore;

    @TableField("correct_rate")
    private BigDecimal correctRate;

    @TableField("coverage_rate")
    private BigDecimal coverageRate;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("predicted_score")
    private BigDecimal predictedScore;

    @TableField("student_id")
    private Long studentId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAnalysisText() {
        return analysisText;
    }

    public void setAnalysisText(String analysisText) {
        this.analysisText = analysisText;
    }

    public BigDecimal getAvgMastery() {
        return avgMastery;
    }

    public void setAvgMastery(BigDecimal avgMastery) {
        this.avgMastery = avgMastery;
    }

    public BigDecimal getBaseScore() {
        return baseScore;
    }

    public void setBaseScore(BigDecimal baseScore) {
        this.baseScore = baseScore;
    }

    public BigDecimal getCorrectRate() {
        return correctRate;
    }

    public void setCorrectRate(BigDecimal correctRate) {
        this.correctRate = correctRate;
    }

    public BigDecimal getCoverageRate() {
        return coverageRate;
    }

    public void setCoverageRate(BigDecimal coverageRate) {
        this.coverageRate = coverageRate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public BigDecimal getPredictedScore() {
        return predictedScore;
    }

    public void setPredictedScore(BigDecimal predictedScore) {
        this.predictedScore = predictedScore;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }
}
