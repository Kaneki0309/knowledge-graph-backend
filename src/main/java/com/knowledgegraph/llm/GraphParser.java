package com.knowledgegraph.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowledgegraph.entity.AnalysisResult;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class GraphParser {
    private final ObjectMapper objectMapper;

    public GraphParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 把大模型返回的图谱 JSON 解析成待入库的 AnalysisResult 实体（不落库，由 Service 负责 insert）。
     *
     * @param llmJson       大模型返回的原始字符串（可能带 ```json 围栏）
     * @param materialId    所属材料 id，用于生成知识点 ID
     * @param extractedText 文件抽取出的正文（写入 extracted_text 列）
     */
    public AnalysisResult parse(String llmJson, Long materialId, String extractedText) throws JsonProcessingException {
        AnalysisResult result = new AnalysisResult();

        // 1. 剥掉模型可能包上的 ```json 围栏并解析
        String clean = llmJson.replace("```json", "").replace("```", "").trim();
        JsonNode root = objectMapper.readTree(clean);

        // 2. node_type -> 知识点 ID 前缀（每类独立从 001 起编号）
        Map<String, String> prefixMap = Map.of(
                "KNOWLEDGE", "kp", "CAPABILITY", "cap", "GOAL", "goal",
                "IDEOLOGY", "ide", "PROBLEM", "prob");
        Map<String, Integer> counter = new HashMap<>();

        // 3. 遍历知识点：生成 ID，并建立 名称 -> ID 映射
        List<Map<String, Object>> nodes = new ArrayList<>();
        Map<String, String> nameToId = new HashMap<>();
        for (JsonNode kp : root.path("knowledge_points")) {
            String name = kp.path("name").asText();
            String desc = kp.path("description").asText();
            String nodeType = kp.path("node_type").asText();
            String prefix = prefixMap.getOrDefault(nodeType, "kp");

            int seq = counter.getOrDefault(prefix, 0) + 1;
            counter.put(prefix, seq);
            String id = prefix + "_" + materialId + "_" + String.format("%03d", seq);

            nameToId.put(name, id);

            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", id);
            node.put("name", name);
            node.put("description", desc);
            node.put("node_type", nodeType);
            nodes.add(node);
        }

        // 4. 遍历关系：把 source/target 的名称换成上一步生成的 ID
        List<Map<String, Object>> edges = new ArrayList<>();
        for (JsonNode rel : root.path("relationships")) {
            String source = nameToId.get(rel.path("source").asText());
            String target = nameToId.get(rel.path("target").asText());
            if (source == null || target == null) {
                continue;   // 名称对不上（模型瞎编的知识点）的边直接跳过，不存 null
            }

            Map<String, Object> edge = new LinkedHashMap<>();
            edge.put("source", source);
            edge.put("target", target);
            edge.put("type", rel.path("type").asText());
            edge.put("label", rel.path("label").asText());
            edges.add(edge);
        }

        // 5. 回填实体：JSON 列统一转成字符串再 set
        result.setMaterialId(materialId);
        result.setAnalysisModel("mock");                 // 以后换星火时改成 "星火"
        result.setAnalysisTime(LocalDateTime.now());
        result.setExtractedText(extractedText);
        result.setSummary(root.path("summary").asText());
        result.setKnowledgeGraph(objectMapper.writeValueAsString(nodes));
        result.setRelationships(objectMapper.writeValueAsString(edges));
        // entities 本轮先留 null

        return result;
    }
}
