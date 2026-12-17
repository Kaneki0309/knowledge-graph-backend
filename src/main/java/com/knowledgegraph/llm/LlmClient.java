package com.knowledgegraph.llm;

import java.util.List;
import java.util.Map;

/**
 * 大模型客户端抽象。
 *
 * 设计要点：换模型只换实现类（MockLlmClient / DeepSeekClient / 以后的 SparkLlmClient），
 * 业务代码一行不动 —— 这就是抽象的价值。
 */
public interface LlmClient {

    /**
     * 单轮、纯文本对话。保留给 M3 知识图谱分析用（那一步不需要工具）。
     */
    String chat(String systemPrompt, String userPrompt);

    /**
     * 带工具的多轮对话：只发一次请求，返回"这一轮模型说了什么"。
     * 完整的对话历史由调用方（AgentLoop）维护和追加。
     *
     * @param messages 完整对话历史，形如 [{"role":"system|user|assistant|tool", ...}]
     * @param tools    工具定义列表（给模型看的"说明书"）；传 null 表示这轮不带工具
     */
    Reply chatWithTools(List<Map<String, Object>> messages, List<Map<String, Object>> tools);

    /**
     * 模型的一次回复。
     *
     * @param content          最终回答文本（模型要调工具时通常是空字符串）
     * @param reasoningContent 思维链 —— 就是 ReAct 里的 Thought
     * @param toolCalls        模型要求调用的工具；为空表示这一轮就是最终回答
     */
    record Reply(String content, String reasoningContent, List<ToolCall> toolCalls) {

        public boolean hasToolCalls() {
            return toolCalls != null && !toolCalls.isEmpty();
        }
    }

    /**
     * 模型要求调用的一次工具。
     *
     * @param arguments 模型给的参数，是【JSON 文本】而不是对象，调用方需要二次解析
     */
    record ToolCall(String id, String name, String arguments) {
    }
}
