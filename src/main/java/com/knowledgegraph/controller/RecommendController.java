package com.knowledgegraph.controller;

import com.knowledgegraph.common.Result;
import com.knowledgegraph.entity.QuestionRecommendation;
import com.knowledgegraph.service.RecommendService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    private final RecommendService recommendService;

    public RecommendController(RecommendService recommendService) {
        this.recommendService = recommendService;
    }

    /**
     * 触发一次 AI 推荐。
     *
     * 与出题接口（Workflow）不同，这里是 Agent：
     * 模型自主决定查哪些薄弱点、选哪些题，并调用工具把推荐落库。
     *
     * studentId 取自 token（拦截器已放入 request 的 userId），不由客户端传 —— 防止越权给别人推荐。
     */
    @PostMapping("/{materialId}")
    public Result<String> recommend(@PathVariable Long materialId, HttpServletRequest request) {
        Long studentId = (Long) request.getAttribute("userId");
        return Result.success(recommendService.recommend(studentId, materialId));
    }

    /** 查询当前学生已生成的推荐（按优先级倒序） */
    @GetMapping
    public Result<List<QuestionRecommendation>> list(HttpServletRequest request) {
        Long studentId = (Long) request.getAttribute("userId");
        return Result.success(recommendService.listByStudentId(studentId));
    }
}
