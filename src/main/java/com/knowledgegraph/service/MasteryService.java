package com.knowledgegraph.service;

import com.knowledgegraph.entity.StudentKnowledgeMastery;

import java.util.List;

public interface MasteryService {
    void updateAfterAnswer(Long studentId, Long questionId);
    void recompute(Long studentId, String knowledgePointId);
    List<StudentKnowledgeMastery> getByStudent(Long studentId);
}
