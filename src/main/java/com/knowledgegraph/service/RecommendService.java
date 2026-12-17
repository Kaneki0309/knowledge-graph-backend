package com.knowledgegraph.service;

import com.knowledgegraph.entity.QuestionRecommendation;

import java.util.List;

public interface RecommendService {

    /**
     * 跑一次 Agent 推荐：模型自主决定查哪些薄弱点、选哪些题，并调用工具把推荐落库。
     *
     * @return 模型给出的中文总结（哪些题、为什么推荐）
     */
    String recommend(Long studentId, Long materialId);

    List<QuestionRecommendation> listByStudentId(Long studentId);
}
