package com.knowledgegraph.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 题目表 questions
 * 注意：type / category / difficulty / level / scene 的取值是【中文枚举】，
 * 入库时必须写中文（如"选择题"、"中等"、"基础"），写英文会报 Data truncated。
 */
@TableName("questions")
public class Question {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String content;
    private String type;              // 选择题/填空题/简答题/编程题/计算题/分析题/综合题
    private String category;          // 概念题/应用题/分析题/综合题/计算题
    private String difficulty;        // 简单/中等/困难
    private String level;             // 基础/进阶/拓展
    private String answer;
    private String explanation;

    @TableField("difficulty_score")
    private BigDecimal difficultyScore;
    private BigDecimal importance;
    @TableField("mastery_threshold")
    private BigDecimal masteryThreshold;

    private Integer points;           // 默认 10
    @TableField("time_limit")
    private Integer timeLimit;        // 默认 30
    @TableField("estimated_time")
    private Integer estimatedTime;    // 默认 5

    @TableField("material_id")
    private Long materialId;
    @TableField("creator_id")
    private Long creatorId;

    private String source;            // MANUAL / AI_GENERATED / STUDENT_AI_GENERATED
    private String status;            // DRAFT / PUBLISHED / ARCHIVED
    private String scene;
    private String tags;

    @TableField("created_at")
    private LocalDateTime createdAt;
    @TableField("updated_at")
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public BigDecimal getDifficultyScore() {
        return difficultyScore;
    }

    public void setDifficultyScore(BigDecimal difficultyScore) {
        this.difficultyScore = difficultyScore;
    }

    public BigDecimal getImportance() {
        return importance;
    }

    public void setImportance(BigDecimal importance) {
        this.importance = importance;
    }

    public BigDecimal getMasteryThreshold() {
        return masteryThreshold;
    }

    public void setMasteryThreshold(BigDecimal masteryThreshold) {
        this.masteryThreshold = masteryThreshold;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public Integer getTimeLimit() {
        return timeLimit;
    }

    public void setTimeLimit(Integer timeLimit) {
        this.timeLimit = timeLimit;
    }

    public Integer getEstimatedTime() {
        return estimatedTime;
    }

    public void setEstimatedTime(Integer estimatedTime) {
        this.estimatedTime = estimatedTime;
    }

    public Long getMaterialId() {
        return materialId;
    }

    public void setMaterialId(Long materialId) {
        this.materialId = materialId;
    }

    public Long getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(Long creatorId) {
        this.creatorId = creatorId;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getScene() {
        return scene;
    }

    public void setScene(String scene) {
        this.scene = scene;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
