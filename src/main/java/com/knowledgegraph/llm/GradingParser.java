package com.knowledgegraph.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowledgegraph.entity.StudentAnswer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class GradingParser {

    private final ObjectMapper objectMapper;

    public GradingParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public StudentAnswer parse(String llmJson, BigDecimal maxScore) throws Exception {
        // 1. 剥 ```json 围栏
        String cleaned = llmJson.trim();
        if (cleaned.startsWith("```")) {
            int firstNewline = cleaned.indexOf('\n');
            int lastFence = cleaned.lastIndexOf("```");
            cleaned = cleaned.substring(firstNewline + 1, lastFence).trim();
        }

        JsonNode root = objectMapper.readTree(cleaned);
        StudentAnswer sa = new StudentAnswer();

        // 2. score：decimalValue 拿值，用 compareTo 钳到 [0, maxScore]
        BigDecimal raw = root.path("score").decimalValue();
        if (raw.compareTo(BigDecimal.ZERO) < 0) raw = BigDecimal.ZERO;
        if (raw.compareTo(maxScore) > 0) raw = maxScore;
        sa.setScore(raw);
        sa.setAiScore(raw);          // AI 分与最终分同值

        // 3. 其余字段
        sa.setIsCorrect(root.path("is_correct").asBoolean(false));
        sa.setFeedback(root.path("feedback").asText(""));
        sa.setDetailedFeedback(root.path("detailed_feedback").asText(""));
        sa.setKeyPoints(arrayToJson(root.path("key_points")));
        sa.setSuggestions(arrayToJson(root.path("suggestions")));
        sa.setGradingMethod("AI");

        return sa;
    }

    private String arrayToJson(JsonNode node) {
        if (node == null || !node.isArray() || node.isEmpty()) return null;
        List<String> list = new ArrayList<>();
        node.forEach(n -> list.add(n.asText()));
        try {
            return objectMapper.writeValueAsString(list);
        } catch (Exception e) {
            return null;
        }
    }
}
