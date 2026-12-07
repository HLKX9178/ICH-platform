package com.example.heritage.common.trace;

/**
 * 当前请求的 traceId 持有者。
 *
 * <p>用 ThreadLocal 而非把 traceId 一路传参：它只服务于日志与响应，
 * 不属于业务语义，传参会污染所有方法签名。</p>
 *
 * <p>必须由 {@link TraceIdFilter} 在 finally 中清理，否则线程池复用时会串号。</p>
 */
public final class TraceIdHolder {

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private TraceIdHolder() {
    }

    public static void set(String traceId) {
        HOLDER.set(traceId);
    }

    public static String get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
