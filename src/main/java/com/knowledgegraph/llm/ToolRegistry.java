package com.knowledgegraph.llm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 工具注册表 —— 把你后端能做的事，暴露给模型。
 *
 * 核心认知：模型不执行任何东西。它只是"说"要调哪个工具，
 * 真正的执行永远发生在这里。
 *
 * 两条职责：
 *   1. definitions() —— 给模型看的说明书（name / description / 参数 JSON Schema）
 *   2. execute()     —— 模型点名要调工具时，真正去执行
 *
 * 刻意不做成 @Component：工具集合是用例相关的（M4 一套、M5 另一套），
 * 由调用方 new 一个、注册自己需要的工具，比共享一个可变单例更清晰。
 */
public class ToolRegistry {

    /** 工具名 → 执行函数。入参是模型给的原始 JSON 文本，出参是回灌给模型的字符串 */
    private final Map<String, Function<String, String>> handlers = new LinkedHashMap<>();

    /** 给模型看的工具定义。用 LinkedHashMap/ArrayList 保持注册顺序，便于日志排查 */
    private final List<Map<String, Object>> definitions = new ArrayList<>();

    /**
     * 注册一个工具，支持链式调用：
     * registry.register("a", ...).register("b", ...);
     */
    public ToolRegistry register(String name,
                                 String description,
                                 Map<String, Object> parameters,
                                 Function<String, String> handler) {
        Map<String, Object> function = new LinkedHashMap<>();
        function.put("name", name);
        function.put("description", description);
        function.put("parameters", parameters);

        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        tool.put("function", function);

        definitions.add(tool);
        handlers.put(name, handler);
        return this;
    }

    /** 工具定义列表，直接塞进请求体的 tools 字段 */
    public List<Map<String, Object>> definitions() {
        return definitions;
    }

    /**
     * 执行模型指定的工具。
     *
     * 【刻意不抛异常】：工具不存在、或工具内部报错时，
     * 把错误作为字符串返回给模型，让模型看到错误后有机会自己纠正。
     * 直接往外抛会让整个 Agent 请求失败，而多数情况下模型换个参数就能成功。
     *
     * 注意：这不代表可以不校验。业务正确性由工具实现自己负责 ——
     * 模型的输出永远要当作"不可信输入"对待。
     */
    public String execute(String name, String argumentsJson) {
        Function<String, String> handler = handlers.get(name);
        if (handler == null) {
            return "{\"error\":\"未知工具：" + name + "\"}";
        }
        try {
            return handler.apply(argumentsJson);
        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }
}
