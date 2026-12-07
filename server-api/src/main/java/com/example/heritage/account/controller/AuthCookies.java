package com.example.heritage.account.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

/**
 * 刷新令牌 Cookie 的读写约定。
 *
 * <p>三个属性缺一不可：</p>
 * <ul>
 *   <li>{@code HttpOnly}：JS 读不到，XSS 成功也偷不走长期凭证；</li>
 *   <li>{@code Path=/auth}：只有刷新和退出会带上它，业务接口的请求里不出现，减少被抓包复用的机会；</li>
 *   <li>{@code SameSite=Lax}：跨站请求不携带，缓解 CSRF。</li>
 * </ul>
 *
 * <p>{@code Secure} 由配置控制：本地 http 下开启会导致 Cookie 写不进去，
 * 生产（https）必须开启，见 {@code app.cookie-secure}。</p>
 */
final class AuthCookies {

    static final String REFRESH_COOKIE = "refresh_token";
    private static final String COOKIE_PATH = "/auth";

    private AuthCookies() {
    }

    static void write(HttpServletResponse response, String value, long maxAgeSeconds, boolean secure) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    static void clear(HttpServletResponse response, boolean secure) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
