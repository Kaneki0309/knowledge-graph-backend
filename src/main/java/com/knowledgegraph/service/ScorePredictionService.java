package com.knowledgegraph.service;

import com.knowledgegraph.entity.ScorePrediction;

public interface ScorePredictionService {
    ScorePrediction predict(Long studentId);
    ScorePrediction getLatest(Long studentId);
}
