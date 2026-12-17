package com.knowledgegraph.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生知识点掌握度表 student_knowledge_mastery
 *
 * knowledge_point_id 是字符串 ID（如 kp_94_001），与 analysis_results.knowledge_graph 里的一致，
 * 不是外键。mastery_level 取值 0~1，越低说明越薄弱。
 *
 * 注意这张表【没有 created_at】，只有 updated_at（ON UPDATE CURRENT_TIMESTAMP）。
 */
@TableName("student_knowledge_mastery")
public class StudentKnowledgeMastery {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("student_id")
    private Long studentId;

    @TableField("material_id")
    private Long materialId;

    @TableField("knowledge_point_id")
    private String knowledgePointId;

    @TableField("mastery_level")
    private BigDecimal masteryLevel;

    @TableField("correct_count")
    private Integer correctCount;

    @TableField("total_count")
    private Integer totalCount;

    @TableField("last_practice_at")
    private LocalDateTime lastPracticeAt;

    @TableField("node_type")
    private String nodeType;              // KNOWLEDGE / CAPABILITY / GOAL / IDEOLOGY / PROBLEM

    @TableField("updated_at")
    private LocalDateTime updatedAt;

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

    public Long getMaterialId() {
        return materialId;
    }

    public void setMaterialId(Long materialId) {
        this.materialId = materialId;
    }

    public String getKnowledgePointId() {
        return knowledgePointId;
    }

    public void setKnowledgePointId(String knowledgePointId) {
        this.knowledgePointId = knowledgePointId;
    }

    public BigDecimal getMasteryLevel() {
        return masteryLevel;
    }

    public void setMasteryLevel(BigDecimal masteryLevel) {
        this.masteryLevel = masteryLevel;
    }

    public Integer getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(Integer correctCount) {
        this.correctCount = correctCount;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public LocalDateTime getLastPracticeAt() {
        return lastPracticeAt;
    }

    public void setLastPracticeAt(LocalDateTime lastPracticeAt) {
        this.lastPracticeAt = lastPracticeAt;
    }

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
