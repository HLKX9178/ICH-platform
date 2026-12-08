package com.example.heritage.ai.provider;

import java.util.List;

/**
 * 一条对话消息。
 *
 * <p>{@code toolCalls} 与 {@code toolCallId} 只为工具调用协议服务：
 * 前者挂在 assistant 消息上（模型说"我要调这些工具"），后者挂在 tool 消息上
 * （"这是第 N 次调用的结果"）。两者都为空的普通消息占绝大多数。</p>
 *
 * @param images     图片 data URL，只有用户消息可能带；不进历史上下文（体积太大）
 */
public record ChatMessage(String role, String content, List<String> images,
                          List<ToolCall> toolCalls, String toolCallId) {

    public static ChatMessage system(String content) {
        return new ChatMessage("system", content, List.of(), List.of(), null);
    }

    public static ChatMessage user(String content) {
        return new ChatMessage("user", content, List.of(), List.of(), null);
    }

    public static ChatMessage user(String content, List<String> images) {
        return new ChatMessage("user", content, images, List.of(), null);
    }

    public static ChatMessage assistant(String content) {
        return new ChatMessage("assistant", content, List.of(), List.of(), null);
    }

    public static ChatMessage assistantWithTools(String content, List<ToolCall> toolCalls) {
        return new ChatMessage("assistant", content, List.of(), toolCalls, null);
    }

    public static ChatMessage tool(String toolCallId, String content) {
        return new ChatMessage("tool", content, List.of(), List.of(), toolCallId);
    }
}
