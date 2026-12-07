package com.example.heritage.account.controller;

import com.example.heritage.account.dto.LoginDTO;
import com.example.heritage.account.service.AuthService;
import com.example.heritage.account.vo.LoginVO;
import com.example.heritage.account.vo.MeVO;
import com.example.heritage.common.result.Result;
import com.example.heritage.common.trace.TraceIdHolder;
import com.example.heritage.common.web.RequestMeta;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：登录、刷新、退出、当前账号。
 *
 * <p>路径在 {@code /auth/**} 下，整体放行；其中 {@code /auth/me} 依赖 token，
 * 没有登录态时由 Service 抛 401，不放行会造成"刷新页面就 401 死循环"。</p>
 */
@Slf4j
@Tag(name = "认证")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final boolean cookieSecure;

    public AuthController(AuthService authService,
                          @Value("${app.cookie-secure:false}") boolean cookieSecure) {
        this.authService = authService;
        this.cookieSecure = cookieSecure;
    }

    @Operation(summary = "登录", description = "成功后在 HttpOnly Cookie 写入 refresh token，响应体返回 access token")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto, HttpServletResponse response) {
        AuthService.LoginResult result = authService.login(dto, RequestMeta.current());
        AuthCookies.write(response, result.refreshToken(), authService.refreshTtlSeconds(), cookieSecure);
        return Result.ok(result.body());
    }

    @Operation(summary = "刷新令牌", description = "用 Cookie 中的 refresh token 换新的一对令牌；旧令牌立即失效")
    @PostMapping("/refresh")
    public Result<LoginVO> refresh(
            @CookieValue(name = AuthCookies.REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        AuthService.LoginResult result = authService.refresh(refreshToken, RequestMeta.current());
        AuthCookies.write(response, result.refreshToken(), authService.refreshTtlSeconds(), cookieSecure);
        return Result.ok(result.body());
    }

    @Operation(summary = "退出登录", description = "吊销当前刷新令牌并清空 Cookie；重复调用不报错")
    @PostMapping("/logout")
    public Result<Void> logout(
            @CookieValue(name = AuthCookies.REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        authService.logout(refreshToken);
        AuthCookies.clear(response, cookieSecure);
        log.info("账号退出登录 traceId={}", TraceIdHolder.get());
        return Result.ok();
    }

    @Operation(summary = "当前登录者", description = "前端刷新页面后用它恢复用户上下文")
    @GetMapping("/me")
    public Result<MeVO> me() {
        return Result.ok(authService.me());
    }
}
