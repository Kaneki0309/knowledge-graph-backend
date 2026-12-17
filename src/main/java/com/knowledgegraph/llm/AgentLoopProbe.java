package com.knowledgegraph.llm;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * T3 验证用：用假工具跑一遍 AgentLoop，确认循环能走到最终回答。
 *
 * 只在 probe profile 下生效。验证通过后连同 SparkToolCallProbe 一起删掉。
 */
@Component
@Profile("probe")
@Order(2)
public class AgentLoopProbe implements CommandLineRunner {

    private final AgentLoop agentLoop;

    public AgentLoopProbe(AgentLoop agentLoop) {
        this.agentLoop = agentLoop;
    }

    @Override
    public void run(String... args) {
        System.out.println("\n===== T3: AgentLoop 冒烟测试 =====");

        ToolRegistry registry = new ToolRegistry()
                .register("getKnowledgeGraph",
                        "查询指定材料已构建的知识图谱节点列表。回答任何与材料知识点相关的问题前必须调用。",
                        materialIdSchema(),
                        argumentsJson -> "{\"points\":["
                                + "{\"id\":\"kp_94_001\",\"name\":\"Android环境搭建\"},"
                                + "{\"id\":\"kp_94_002\",\"name\":\"ListView适配器\"}]}");

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是助手。需要数据时必须调用工具，不得凭记忆回答。"));
        messages.add(Map.of("role", "user", "content", "材料 94 有哪些知识点？"));

        String answer = agentLoop.run(messages, registry);

        System.out.println("--- 最终回答 ---");
        System.out.println(answer);
        System.out.println("--- 累积消息条数: " + messages.size() + " ---");
    }

    /** 参数 JSON Schema：{"type":"object","properties":{...},"required":[...]} */
    private Map<String, Object> materialIdSchema() {
        Map<String, Object> materialId = new LinkedHashMap<>();
        materialId.put("type", "integer");
        materialId.put("description", "材料 ID");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("materialId", materialId);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("materialId"));
        return schema;
    }
}
