package com.example.heritage.ai.provider;

import java.util.List;
import java.util.function.Consumer;

/**
 * 离线对话模型：不联网的占位实现。
 *
 * <p>它不生成回答 —— 问答在离线模式下走"抽取式"策略（见 {@code ChatService}），
 * 用检索到的原文段落拼答案。这个类只负责拍图识别的降级返回：
 * 告诉用户"没有视觉模型可用"，而不是抛 503 让整个页面白屏。</p>
 */
public class OfflineLlmClient implements LlmClient {

    private static final String DEGRADED_JSON = """
            {"category":"未知","name":"无法识别","meaning":"当前未配置视觉模型，无法识别图片内容",
             "era":"未知","confidence":0,"tags":[]}
            """;

    @Override
    public StreamOutcome stream(List<ChatMessage> messages, List<Object> tools, Consumer<String> onDelta) {
        return new StreamOutcome("", List.of());
    }

    @Override
    public String completeJson(List<ChatMessage> messages, boolean jsonMode) {
        return DEGRADED_JSON;
    }
}
