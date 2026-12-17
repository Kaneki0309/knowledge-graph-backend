package com.knowledgegraph.controller;

import com.knowledgegraph.entity.ScorePrediction;
import com.knowledgegraph.service.ScorePredictionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/predictions")
public class ScorePredictionController {

    private final ScorePredictionService predictionService;

    public ScorePredictionController(ScorePredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/generate")
    public ScorePrediction generate(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return predictionService.predict(userId);
    }

    @GetMapping("/me")
    public ScorePrediction myLatest(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return predictionService.getLatest(userId);
    }
}
