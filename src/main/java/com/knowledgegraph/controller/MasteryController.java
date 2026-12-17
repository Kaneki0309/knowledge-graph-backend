package com.knowledgegraph.controller;

import com.knowledgegraph.entity.StudentKnowledgeMastery;
import com.knowledgegraph.service.MasteryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mastery")
public class MasteryController {

    private final MasteryService masteryService;

    public MasteryController(MasteryService masteryService) {
        this.masteryService = masteryService;
    }

    @GetMapping("/me")
    public List<StudentKnowledgeMastery> myMastery(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return masteryService.getByStudent(userId);
    }

    @PostMapping("/recompute")
    public void recompute(@RequestParam Long studentId, @RequestParam String knowledgePointId) {
        masteryService.recompute(studentId, knowledgePointId);
    }
}
