package com.knowledgegraph.controller;

import com.knowledgegraph.common.Result;
import com.knowledgegraph.entity.Question;
import com.knowledgegraph.service.QuestionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    /**
     * 按材料的知识图谱生成题目。创建人取自 token（拦截器已放入 request 的 userId）。
     */
    @PostMapping("/generate/{materialId}")
    public Result<List<Long>> generate(@PathVariable Long materialId,
                                       HttpServletRequest request) throws IOException {
        Long creatorId = (Long) request.getAttribute("userId");
        List<Long> ids = questionService.generate(materialId, creatorId);
        return Result.success(ids);
    }

    /**
     * 查询某材料下已生成的题目（按 id 倒序）
     */
    @GetMapping("/{materialId}")
    public Result<List<Question>> list(@PathVariable Long materialId) {
        return Result.success(questionService.listByMaterialId(materialId));
    }
}
