package com.knowledgegraph.controller;

import com.knowledgegraph.common.Result;
import com.knowledgegraph.entity.AnalysisResult;
import com.knowledgegraph.service.AnalysisService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    /**
     * 触发材料分析：抽取文本 -> 调用大模型 -> 构建知识图谱 -> 落库
     */
    @PostMapping("/{materialId}")
    public Result<Long> analyze(@PathVariable Long materialId) throws IOException {
        Long id = analysisService.analyze(materialId);
        return Result.success(id);
    }

    /**
     * 查询某材料最近一次的知识图谱分析结果
     */
    @GetMapping("/{materialId}")
    public Result<AnalysisResult> getByMaterialId(@PathVariable Long materialId) {
        return Result.success(analysisService.getByMaterialId(materialId));
    }
}
