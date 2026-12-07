package com.example.heritage.security;

import com.example.heritage.common.result.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 未认证时的出口：返回 401 + 统一结构。
 *
 * <p>会读取 {@link JwtAuthenticationFilter} 留下的错误码，
 * 用于区分"没带 token"（40101）与"token 过期"（40102）——
 * 前端对这两者的处理不同：前者跳登录，后者先尝试静默刷新。</p>
 */
@Component
@RequiredArgsConstructor
public class RestAuthEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        Object attribute = request.getAttribute(JwtAuthenticationFilter.ATTR_AUTH_ERROR);
        ErrorCode errorCode = attribute instanceof ErrorCode code ? code : ErrorCode.UNAUTHORIZED;
        SecurityErrorWriter.write(objectMapper, response, errorCode);
    }
}
