package com.example.heritage.account.vo;

import com.example.heritage.account.entity.Account;
import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.account.enums.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 当前登录者信息，供前端刷新页面后恢复上下文。
 *
 * <p>不返回密码、手机号、证件类字段：这个接口调用频率高，且会被前端放进全局状态，
 * 泄露面越大越危险。</p>
 */
@Schema(description = "当前登录者")
public record MeVO(

        @Schema(description = "账号 ID", example = "1")
        Long id,

        @Schema(description = "用户名", example = "admin")
        String username,

        @Schema(description = "角色", example = "ADMIN")
        AccountRole role,

        @Schema(description = "账号状态", example = "ENABLED")
        AccountStatus status,

        @Schema(description = "最近登录时间", example = "2026-12-07T10:00:00+08:00")
        Instant lastLoginAt
) {

    public static MeVO from(Account account) {
        return new MeVO(account.getId(), account.getUsername(), account.getRole(),
                account.getStatus(), account.getLastLoginAt());
    }
}
