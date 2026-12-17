package com.knowledgegraph.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ReAct 循环：想 → 调工具 → 看结果 → 再想，直到模型给出最终回答。
 *
 * 职责切分：
 *   LlmClient   —— 只负责"发一次请求"
 *   AgentLoop   —— 负责"什么时候再发下一次"（这就是 agent 的大脑）
 *   ToolRegistry—— 负责"工具怎么执行"
 *
 * 这三块拆开之后，M4 出题、M5 批改都可以复用同一个 AgentLoop。
 */
@Component
public class
AgentLoop {

    private static final Logger log = LoggerFactory.getLogger(AgentLoop.class);

    /** 默认最大轮数：防止模型反复调工具停不下来（死循环会烧钱） */
    public static final int DEFAULT_MAX_ROUNDS = 6;

    private final LlmClient llmClient;

    public AgentLoop(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    public String run(List<Map<String, Object>> messages, ToolRegistry registry) {
        return run(messages, registry, DEFAULT_MAX_ROUNDS);
    }

    /**
     * 跑一次完整的工具调用循环。
     *
     * 会【就地修改】传入的 messages —— 追加 assistant 和 tool 消息。
     * 这是有意的：调用方需要拿到完整对话历史（落库、排障、算 token）。
     *
     * @return 模型的最终回答；检测到"卡住"时返回 null
     * @throws IllegalStateException 超过轮数上限
     */
    public String run(List<Map<String, Object>> messages, ToolRegistry registry, int maxRounds) {
        String lastSignature = null;

        for (int round = 1; round <= maxRounds; round++) {
            LlmClient.Reply reply = llmClient.chatWithTools(messages, registry.definitions());
            log.debug("[round {}] reasoning={}", round, reply.reasoningContent());

            // ① 先原样回灌 assistant 消息。顺序不能反：
            //    历史必须是 ... assistant(说要调工具) → tool(结果) → assistant(最终回答)
            messages.add(toAssistantMessage(reply));

            // ② 模型没要求调工具 → 这一轮就是最终回答，结束
            if (!reply.hasToolCalls()) {
                return reply.content();
            }

            // ③ 卡住检测：同一批工具 + 同一批参数连续出现 → 判定无进展，提前终止
            String signature = signatureOf(reply.toolCalls());
            if (signature.equals(lastSignature)) {
                log.warn("检测到重复工具调用，提前终止：{}", signature);
                return null;
            }
            lastSignature = signature;

            // ④ 执行工具，把结果作为 tool 消息回灌给模型
            for (LlmClient.ToolCall call : reply.toolCalls()) {
                String result = registry.execute(call.name(), call.arguments());
                log.debug("[round {}] tool={} args={} -> {}", round, call.name(), call.arguments(), result);

                Map<String, Object> toolMsg = new HashMap<>();
                toolMsg.put("role", "tool");
                toolMsg.put("tool_call_id", call.id());   // 必须对应 tool_calls 里的 id
                toolMsg.put("content", result);
                messages.add(toolMsg);
            }
        }

        throw new IllegalStateException("工具调用轮数超过上限 " + maxRounds + "，已强制终止");
    }

    /**
     * 把模型这轮的回复，转成可以塞回 messages 的 assistant 消息。
     *
     * reasoning_content 必须带上 —— DeepSeek 在带 tools 的请求里，
     * 历史轮次的 reasoning_content 要完整回传，漏了会返回 400。
     */
    private Map<String, Object> toAssistantMessage(LlmClient.Reply reply) {
        Map<String, Object> m = new HashMap<>();
        m.put("role", "assistant");
        m.put("content", reply.content() == null ? "" : reply.content());
        m.put("reasoning_content", reply.reasoningContent() == null ? "" : reply.reasoningContent());

        if (reply.hasToolCalls()) {
            List<Map<String, Object>> calls = new ArrayList<>();
            for (LlmClient.ToolCall c : reply.toolCalls()) {
                Map<String, Object> function = new HashMap<>();
                function.put("name", c.name());
                function.put("arguments", c.arguments());   // 原样回传，保持字符串

                Map<String, Object> item = new HashMap<>();
                item.put("id", c.id());
                item.put("type", "function");
                item.put("function", function);
                calls.add(item);
            }
            m.put("tool_calls", calls);
        }
        return m;
    }

    private String signatureOf(List<LlmClient.ToolCall> calls) {
        StringBuilder sb = new StringBuilder();
        for (LlmClient.ToolCall c : calls) {
            sb.append(c.name()).append('|').append(c.arguments()).append(';');
        }
        return sb.toString();
    }
}
