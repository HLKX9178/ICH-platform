package com.example.heritage.account.vo;

import com.example.heritage.account.entity.Account;
import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.account.enums.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 后台账号列表项。
 *
 * <p>{@code displayName} 是"给人看的名字"：普通用户取昵称、传承人取真实姓名、
 * 都没有就退回用户名。管理端列表必须能一眼认出是谁，
 * 只显示 `user123` 这类用户名等于没给信息。</p>
 */
@Schema(description = "后台账号列表项")
public record AccountListVO(

        @Schema(description = "账号 ID", example = "1")
        Long id,

        @Schema(description = "用户名", example = "admin")
        String username,

        @Schema(description = "角色", example = "ADMIN")
        AccountRole role,

        @Schema(description = "状态", example = "ENABLED")
        AccountStatus status,

        @Schema(description = "展示名：昵称 > 真实姓名 > 用户名", example = "演示用户")
        String displayName,

        @Schema(description = "最近登录时间", example = "2026-12-07T16:35:15+08:00")
        Instant lastLoginAt,

        @Schema(description = "创建时间", example = "2026-12-07T10:00:00+08:00")
        Instant createdAt
) {

    public static AccountListVO of(Account account, String displayName) {
        return new AccountListVO(account.getId(), account.getUsername(), account.getRole(),
                account.getStatus(), displayName, account.getLastLoginAt(), account.getCreatedAt());
    }
}
