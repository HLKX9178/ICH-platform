package com.example.heritage.ai.provider;

/**
 * 模型发起的工具调用请求。
 *
 * @param id        调用 ID，回填工具结果时要用它对应
 * @param name      工具名，必须在白名单内
 * @param arguments 参数字符串（模型给的是 JSON 文本，服务端解析后还要校验）
 */
public record ToolCall(String id, String name, String arguments) {
}
