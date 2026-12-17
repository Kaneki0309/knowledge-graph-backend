package com.knowledgegraph.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DeepSeek 真机实现（OpenAI 兼容接口）。
 *
 * 只有 llm.provider=deepseek 时才生效。
 * 官方文档：https://api-docs.deepseek.com/zh-cn/
 *
 * 职责边界：只负责"发一次请求 + 把响应解析成 Reply"。
 * 循环由 AgentLoop 负责，工具执行由 ToolRegistry 负责。
 */
@Service
@ConditionalOnProperty(name = "llm.provider", havingValue = "deepseek")
public class DeepSeekClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekClient.class);

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final ObjectMapper mapper;

    public DeepSeekClient(@Value("${llm.api-key}") String apiKey,
                          @Value("${llm.base-url}") String baseUrl,
                          @Value("${llm.model}") String model,
                          ObjectMapper mapper) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
        this.mapper = mapper;
    }

    /**
     * 单轮纯文本：内部直接复用 chatWithTools（只是不带工具）。
     * 复用而不是复制一份 HTTP 代码，这样只有一处需要维护。
     */
    @Override
    public String chat(String systemPrompt, String userPrompt) {
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userPrompt));
        return chatWithTools(messages, null).content();
    }

    @Override
    public Reply chatWithTools(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        JsonNode message = post(messages, tools)
                .path("choices").path(0).path("message");

        // arguments 是【字符串】，这里保持原样传出去，由工具实现自己二次解析
        List<ToolCall> calls = new ArrayList<>();
        for (JsonNode c : message.path("tool_calls")) {
            calls.add(new ToolCall(
                    c.path("id").asText(),
                    c.path("function").path("name").asText(),
                    c.path("function").path("arguments").asText()));
        }

        // asText("") 的带参重载：遇到 JSON null 或字段缺失时返回空串，
        // 而无参的 asText() 会把 NullNode 变成字面量字符串 "null"。
        return new Reply(
                message.path("content").asText(""),
                message.path("reasoning_content").asText(""),
                calls);
    }

    /** 发一次请求，返回响应 JSON 的根节点 */
    private JsonNode post(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
        }

        try {
            String raw = RestClient.create()
                    .post()
                    .uri(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(mapper.writeValueAsString(body))
                    .retrieve()
                    .body(String.class);

            log.debug("DeepSeek usage: {}", mapper.readTree(raw).path("usage"));
            return mapper.readTree(raw);

        } catch (RestClientResponseException e) {
            // 主流程错误必须暴露：带上响应体一起抛，否则你看不到服务端说了什么
            log.error("DeepSeek 调用失败 HTTP {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new IllegalStateException("大模型调用失败：" + e.getStatusCode(), e);
        } catch (Exception e) {
            log.error("DeepSeek 调用异常", e);
            throw new IllegalStateException("大模型调用异常：" + e.getMessage(), e);
        }
    }
}
