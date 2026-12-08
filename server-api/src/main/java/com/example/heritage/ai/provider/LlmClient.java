package com.example.heritage.ai.provider;

import java.util.List;
import java.util.function.Consumer;

/**
 * 对话模型客户端。
 *
 * <p>只定义一个流式方法：本项目所有对外回答都走 SSE，
 * 非流式场景（拍图识别）用 {@link #completeJson}，它内部复用同一套 HTTP 逻辑。</p>
 */
public interface LlmClient {

    /**
     * 流式对话，逐段回调增量文本。
     *
     * @param messages 完整上下文（含 system）
     * @param tools    可用工具；空列表表示不允许调用工具
     * @param onDelta  增量回调，实现方不得在其中抛异常给调用链
     * @return 本轮结束时的完整内容与（可能为空的）工具调用请求
     */
    StreamOutcome stream(List<ChatMessage> messages, List<Object> tools, Consumer<String> onDelta);

    /**
     * 一次性拿结构化输出（拍图识别用）。
     *
     * <p>{@code jsonMode} 为 true 时要求模型只返回 JSON：
     * 能设 {@code response_format} 就设，不能设就靠 prompt 约束 + 解析兜底。</p>
     */
    String completeJson(List<ChatMessage> messages, boolean jsonMode);

    /**
     * @param content   本轮生成的文本
     * @param toolCalls 模型要求的工具调用；非空时 content 通常为空
     */
    record StreamOutcome(String content, List<ToolCall> toolCalls) {
    }
}
