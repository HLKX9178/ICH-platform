package com.example.heritage.security;

import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * 取当前登录者的便捷入口。
 *
 * <p>Controller 不直接操作 SecurityContext：一是样板代码多，
 * 二是这层薄封装将来要支持"后台任务模拟调用"时只改一处。</p>
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<LoginAccount> currentOrEmpty() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginAccount account) {
            return Optional.of(account);
        }
        return Optional.empty();
    }

    public static LoginAccount current() {
        return currentOrEmpty().orElseThrow(() -> BizException.of(ErrorCode.UNAUTHORIZED));
    }

    public static Long currentAccountId() {
        return current().accountId();
    }
}
