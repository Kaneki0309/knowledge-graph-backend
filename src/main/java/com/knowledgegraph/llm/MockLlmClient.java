package com.knowledgegraph.llm;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 假的大模型实现：不花钱、不联网，用于本地联调和跑测试。
 *
 * 只有 llm.provider=mock（或完全不配置 llm.provider）时才生效。
 * 加这个条件的原因：Spring 里同一个接口只能有一个可注入的 bean，
 * 否则 AnalysisServiceImpl 注入 LlmClient 时会报"找到多个候选 bean"。
 */
@Service
@ConditionalOnProperty(name = "llm.provider", havingValue = "mock", matchIfMissing = true)
public class MockLlmClient implements LlmClient {

    /** M3 知识图谱分析用的固定返回 */
    @Override
    public String chat(String systemPrompt, String userPrompt) {
        if (systemPrompt != null && systemPrompt.contains("批改")) {
            return """
                {
                  "score": 8,
                  "is_correct": true,
                  "feedback": "回答基本正确，要点覆盖较完整。",
                  "detailed_feedback": "答出了主要概念，但漏掉了适用场景的说明。",
                  "key_points": ["主要概念", "基本用法"],
                  "suggestions": ["补充适用场景与边界条件"]
                }
                """;
        }
        return """
                {
                  "knowledge_points": [
                    {"name": "Android环境搭建", "description": "搭建开发环境与项目结构", "node_type": "KNOWLEDGE"},
                    {"name": "ListView适配器", "description": "列表控件数据绑定", "node_type": "CAPABILITY"}
                  ],
                  "relationships": [
                    {"source": "Android环境搭建", "target": "ListView适配器", "type": "RELATED_TO", "label": "相关"}
                  ],
                  "summary": "本文档讲解 Android 开发基础。"
                }
                """;
    }

    /**
     * 模拟 tool calling：第一轮要求调工具；收到 tool 结果后给出最终回答。
     *
     * 有了它，AgentLoop 不用花 API 的钱就能跑通、就能写单测 —— 这是 T4 的省钱利器。
     */
    @Override
    public Reply chatWithTools(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        boolean hasToolResult = messages.stream()
                .anyMatch(m -> "tool".equals(m.get("role")));

        if (!hasToolResult) {
            String toolName = firstToolName(tools);
            return new Reply(
                    "",
                    "需要先查一下知识图谱，调用 " + toolName + "。",
                    List.of(new ToolCall("mock_call_1", toolName, "{\"materialId\":94}")));
        }
        return new Reply(
                "（Mock）已根据工具返回结果生成回答。",
                "工具结果已拿到，直接总结。",
                List.of());
    }

    /** 取注册的第一个工具名，这样 Mock 不写死具体工具，换工具也不用改 */
    private String firstToolName(List<Map<String, Object>> tools) {
        if (tools == null || tools.isEmpty()) {
            return "noop";
        }
        Object function = tools.get(0).get("function");
        if (function instanceof Map<?, ?> fn && fn.get("name") != null) {
            return fn.get("name").toString();
        }
        return "noop";
    }
}
