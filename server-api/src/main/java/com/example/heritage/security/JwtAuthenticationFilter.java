package com.example.heritage.security;

import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.common.result.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 从 {@code Authorization: Bearer <token>} 恢复登录态。
 *
 * <p>解析失败不在这里直接返回 401，而是把错误码放进 request attribute，
 * 继续走过滤器链：这样 {@code permitAll} 的接口（如拍图识别，游客也能用）
 * 在 token 过期时仍然可以正常访问，而不是被一段失效 token 挡在门外。</p>
 *
 * <p>不做账号状态查询：每请求一次 DB 查会把鉴权成本翻倍，
 * 状态变更通过"刷新令牌失效 + access 15 分钟过期"兜住。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ATTR_AUTH_ERROR = "AUTH_ERROR";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            authenticate(request, header.substring(BEARER_PREFIX.length()).trim());
        }
        chain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String token) {
        try {
            Claims claims = jwtService.parse(token);
            Long accountId = Long.valueOf(claims.getSubject());
            AccountRole role = AccountRole.valueOf(claims.get(JwtService.CLAIM_ROLE, String.class));
            LoginAccount principal = new LoginAccount(accountId, role);

            var authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (ExpiredJwtException e) {
            request.setAttribute(ATTR_AUTH_ERROR, ErrorCode.TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException e) {
            // 只记类型不记内容：token 本身等同于密码，不能进日志
            log.warn("令牌解析失败: {}", e.getClass().getSimpleName());
            request.setAttribute(ATTR_AUTH_ERROR, ErrorCode.UNAUTHORIZED);
        }
    }
}
