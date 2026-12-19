package com.knowledgegraph.llm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowledgegraph.entity.StudentAnswer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class GradingParserTest {

    private final GradingParser parser = new GradingParser(new ObjectMapper());

    @Test
    void parse_normalJson() throws Exception {
        String json = """
                {
                  "score": 8,
                  "is_correct": true,
                  "feedback": "基本正确",
                  "detailed_feedback": "漏了一个要点",
                  "key_points": ["要点一", "要点二"],
                  "suggestions": ["补充边界条件"]
                }
                """;
        StudentAnswer sa = parser.parse(json, new BigDecimal("10"));

        assertEquals(0, sa.getScore().compareTo(new BigDecimal("8")));
        assertTrue(sa.getIsCorrect());
        assertEquals("基本正确", sa.getFeedback());
        assertTrue(sa.getKeyPoints().contains("要点一"));
        assertEquals("AI", sa.getGradingMethod());
    }

    @Test
    void parse_codeFence() throws Exception {
        String json = """
                ```json
                {"score": 6, "is_correct": true, "feedback": "ok", "detailed_feedback": "", "key_points": [], "suggestions": []}
                ```
                """;
        StudentAnswer sa = parser.parse(json, new BigDecimal("10"));
        assertEquals(0, sa.getScore().compareTo(new BigDecimal("6")));
    }

    @Test
    void parse_scoreClamped() throws Exception {
        String high = """
                {"score": 999, "is_correct": true, "feedback": "", "detailed_feedback": "", "key_points": [], "suggestions": []}
                """;
        assertEquals(0, parser.parse(high, new BigDecimal("10")).getScore()
                .compareTo(new BigDecimal("10")));

        String low = """
                {"score": -5, "is_correct": false, "feedback": "", "detailed_feedback": "", "key_points": [], "suggestions": []}
                """;
        assertEquals(0, parser.parse(low, new BigDecimal("10")).getScore()
                .compareTo(BigDecimal.ZERO));
    }
}
