package com.example.heritage.security;

import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 让安全过滤器也能返回统一的 {@link Result} 结构。
 *
 * <p>必要性：{@code @RestControllerAdvice} 捕获不到过滤器链里的异常，
 * 如果不在这里手写响应，401/403 会返回 Spring 默认的空 body 或 HTML，
 * 前端拿到后既没有 code 也没有 traceId，排查只能靠猜。</p>
 */
final class SecurityErrorWriter {

    private SecurityErrorWriter() {
    }

    static void write(ObjectMapper objectMapper, HttpServletResponse response, ErrorCode errorCode)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(errorCode.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), Result.fail(errorCode));
    }
}
