package com.example.heritage.common.result;

import com.example.heritage.common.trace.TraceIdHolder;

/**
 * 统一响应体。
 *
 * <p>{@code code = 0} 表示成功；非 0 时 {@code data} 恒为 null。
 * 保留 HTTP 状态码的真实语义（400/401/403/404/409/429/5xx），
 * 不用"永远 200 + code 判错"那套——那会让浏览器、网关、监控全部失真。</p>
 *
 * @param code    业务码，0 成功
 * @param message 中文提示，可直接展示给用户
 * @param data    业务数据
 * @param traceId 请求链路 ID，报障时把它给后端就能定位
 */
public record Result<T>(int code, String message, T data, String traceId) {

    private static final int SUCCESS_CODE = 0;
    private static final String SUCCESS_MESSAGE = "ok";

    public static <T> Result<T> ok(T data) {
        return new Result<>(SUCCESS_CODE, SUCCESS_MESSAGE, data, TraceIdHolder.get());
    }

    public static Result<Void> ok() {
        return ok(null);
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return new Result<>(errorCode.getCode(), errorCode.getMessage(), null, TraceIdHolder.get());
    }

    /**
     * 用自定义文案覆盖默认提示，仅用于校验失败这类需要指出"哪个字段错了"的场景。
     */
    public static <T> Result<T> fail(ErrorCode errorCode, String message) {
        return new Result<>(errorCode.getCode(), message, null, TraceIdHolder.get());
    }
}
