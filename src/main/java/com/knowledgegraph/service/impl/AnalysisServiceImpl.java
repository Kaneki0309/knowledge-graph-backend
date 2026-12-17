package com.knowledgegraph.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.knowledgegraph.common.ResultCode;
import com.knowledgegraph.entity.AnalysisResult;
import com.knowledgegraph.entity.Material;
import com.knowledgegraph.exception.BusinessException;
import com.knowledgegraph.llm.GraphParser;
import com.knowledgegraph.llm.LlmClient;
import com.knowledgegraph.mapper.AnalysisResultMapper;
import com.knowledgegraph.mapper.MaterialMapper;
import com.knowledgegraph.service.AnalysisService;
import com.knowledgegraph.util.TextExtractor;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.List;

@Service
public class AnalysisServiceImpl extends ServiceImpl<AnalysisResultMapper, AnalysisResult> implements AnalysisService {

    static final String SYSTEM_PROMPT = "你是教学知识图谱构建专家，只输出 JSON，不要任何解释文字。"
            + "格式为：knowledge_points[{name, description, node_type}]、"
            + "relationships[{source, target, type, label}]、summary";
    static final String USER_PROMPT = "请分析以下教学材料并构建知识图谱：\n";

    private final MaterialMapper materialMapper;
    private final TextExtractor textExtractor;
    private final LlmClient llmClient;
    private final GraphParser graphParser;

    public AnalysisServiceImpl(MaterialMapper materialMapper, TextExtractor textExtractor,
                               LlmClient llmClient, GraphParser graphParser) {
        this.materialMapper = materialMapper;
        this.textExtractor = textExtractor;
        this.llmClient = llmClient;
        this.graphParser = graphParser;
    }

    /**
     * 触发一次材料分析：查材料 -> 抽文本 -> 调大模型 -> 解析图谱 -> 落库
     *
     * @return 落库后的 analysis_results 主键 id
     */
    @Override
    public Long analyze(Long materialId) throws IOException {
        Material material = materialMapper.selectById(materialId);
        if (material == null) {
            throw new BusinessException(ResultCode.MATERIAL_NOT_EXIST);
        }

        File file = new File(System.getProperty("user.dir"), material.getFilePath());
        String text = textExtractor.extract(file, material.getFileType());
        String llmJson = llmClient.chat(SYSTEM_PROMPT, USER_PROMPT + text);
        AnalysisResult result = graphParser.parse(llmJson, materialId, text);
        this.save(result);
        return result.getId();
    }

    /**
     * 按材料查最近一次分析结果
     */
    @Override
    public AnalysisResult getByMaterialId(Long materialId) {
        LambdaQueryWrapper<AnalysisResult> q = new LambdaQueryWrapper<>();
        q.eq(AnalysisResult::getMaterialId, materialId)
                .orderByDesc(AnalysisResult::getAnalysisTime);
        List<AnalysisResult> list = this.list(q);
        return list.isEmpty() ? null : list.get(0);
    }
}
