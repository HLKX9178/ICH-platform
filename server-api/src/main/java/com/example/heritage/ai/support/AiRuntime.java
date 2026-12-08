package com.example.heritage.ai.support;

/**
 * AI 运行模式，供接口在 meta 事件里如实告知前端。
 *
 * <p>为什么要把"离线"暴露给前端：离线模式的回答是抽取式的、质量明显低于真实模型，
 * 界面上必须标出来。偷偷降级让用户以为模型就这么笨，是更坏的结果。</p>
 */
public record AiRuntime(String mode, boolean offline, String note) {

    public static AiRuntime remote() {
        return new AiRuntime("remote", false, "已连接模型服务");
    }

    public static AiRuntime offline(String note) {
        return new AiRuntime("offline", true, note);
    }
}
