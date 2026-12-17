package com.knowledgegraph.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.knowledgegraph.entity.AnalysisResult;

import java.io.IOException;

public interface AnalysisService extends IService<AnalysisResult> {
    Long analyze(Long materialId) throws IOException;      // 触发分析，返回落库后的 id
    AnalysisResult getByMaterialId(Long materialId);        // 按材料查图谱
}

