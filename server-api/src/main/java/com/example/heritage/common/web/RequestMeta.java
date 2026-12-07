package com.example.heritage.common.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 请求元信息：User-Agent 与真实客户端 IP。
 *
 * <p>做成 record 而不是往 Service 里塞 {@code HttpServletRequest}：
 * Service 一旦依赖 Servlet API，就只能跑在 Web 线程里，单测和异步任务都会变难。</p>
 *
 * <p>IP 取 {@code X-Forwarded-For} 的第一段（网关/nginx 场景），
 * 否则取 {@code remoteAddr}。注意这只是"记录用途"，不能作为鉴权依据——头部可以伪造。</p>
 */
public record RequestMeta(String userAgent, String ip) {

    private static final int UA_MAX_LENGTH = 300;
    private static final int IP_MAX_LENGTH = 45;

    public static RequestMeta current() {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return new RequestMeta(null, null);
        }
        HttpServletRequest request = servletAttributes.getRequest();
        return new RequestMeta(truncate(request.getHeader("User-Agent"), UA_MAX_LENGTH),
                truncate(resolveIp(request), IP_MAX_LENGTH));
    }

    public static RequestMeta of(String userAgent, String ip) {
        return new RequestMeta(truncate(userAgent, UA_MAX_LENGTH), truncate(ip, IP_MAX_LENGTH));
    }

    private static String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
