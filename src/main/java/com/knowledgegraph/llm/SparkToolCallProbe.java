package com.knowledgegraph.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("probe")
public class SparkToolCallProbe implements CommandLineRunner {

    @Value("${llm.api-key}")  private String apiKey;
    @Value("${llm.base-url}") private String baseUrl;
    @Value("${llm.model}")    private String model;

    @Value("classpath:probe-request.json")
    private Resource requestFile;

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void run(String... args) throws Exception {

        // ① 文件里只取 tools
        JsonNode fileJson = mapper.readTree(requestFile.getInputStream());
        List<Map<String, Object>> tools = mapper.convertValue(fileJson.path("tools"), List.class);

        // ② 可变的 messages
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是助手。需要数据时必须调用工具，不得凭记忆回答。"));
        messages.add(Map.of("role", "user", "content", "材料 94 有哪些知识点？"));

        // ③ 假工具表
        Map<String, String> fakeTools = Map.of(
                "getKnowledgeGraph",
                "{\"points\":[{\"id\":\"kp_94_001\",\"name\":\"Android环境搭建\"},"
                        + "{\"id\":\"kp_94_002\",\"name\":\"ListView适配器\"}]}"
        );

        // ④ 循环
        for (int round = 1; round <= 6; round++) {
            String raw = post(messages, tools);
            JsonNode msg = mapper.readTree(raw).path("choices").path(0).path("message");
            JsonNode toolCalls = msg.path("tool_calls");

            printUsage(round, raw);
            System.out.println("--- 第 " + round + " 轮 reasoning ---");
            System.out.println(msg.path("reasoning_content").asText());

            messages.add(toAssistantMessage(msg));      // 顺序不能反

            if (toolCalls.isMissingNode() || toolCalls.isEmpty()) {
                System.out.println("=== 最终回答 ===");
                System.out.println(msg.path("content").asText());
                break;
            }

            for (JsonNode call : toolCalls) {
                String name   = call.path("function").path("name").asText();
                String argStr = call.path("function").path("arguments").asText();
                String result = fakeTools.getOrDefault(name, "{}");
                System.out.println("调工具: " + name + " | 参数: " + argStr + " | 返回: " + result);

                Map<String, Object> toolMsg = new HashMap<>();
                toolMsg.put("role", "tool");
                toolMsg.put("tool_call_id", call.path("id").asText());
                toolMsg.put("content", result);
                messages.add(toolMsg);
            }
        }
    }

    /** 发一次请求：body = {model, messages, tools} */
    private String post(List<Map<String, Object>> messages, List<Map<String, Object>> tools) throws Exception {
        Map<String, Object> reqBody = new HashMap<>();
        reqBody.put("model", model);
        reqBody.put("messages", messages);
        reqBody.put("tools", tools);
        String body = mapper.writeValueAsString(reqBody);

        try {
            return RestClient.create()
                    .post()
                    .uri(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException e) {
            System.out.println("=== HTTP " + e.getStatusCode() + " ===");
            System.out.println(e.getResponseBodyAsString());
            throw e;                       // 抛出去，别让循环带着空 raw 往下走
        }
    }

    /** 重建 assistant 消息 —— 4 个字段 */
    private Map<String, Object> toAssistantMessage(JsonNode msg) {
        Map<String, Object> m = new HashMap<>();          // 用 HashMap，能放 null
        m.put("role", "assistant");
        m.put("content", msg.path("content").asText(""));
        m.put("reasoning_content", msg.path("reasoning_content").asText(""));   // ⚠️ 不能漏

        JsonNode tc = msg.path("tool_calls");
        if (!tc.isMissingNode() && !tc.isNull() && !tc.isEmpty()) {
            m.put("tool_calls", mapper.convertValue(tc, List.class));
        }
        return m;
    }

    /** 膨胀仪表盘 */
    private void printUsage(int round, String raw) {
        try {
            JsonNode u = mapper.readTree(raw).path("usage");
            System.out.printf("[round %d] prompt=%d (hit=%d miss=%d) completion=%d total=%d%n",
                    round,
                    u.path("completion_tokens_details").path("reasoning_tokens").asInt(),
                    u.path("prompt_tokens").asInt(),
                    u.path("prompt_cache_hit_tokens").asInt(),
                    u.path("prompt_cache_miss_tokens").asInt(),
                    u.path("completion_tokens").asInt(),
                    u.path("total_tokens").asInt());
        } catch (Exception e) {
            System.out.println("usage 解析失败: " + e.getMessage());
        }
    }
}