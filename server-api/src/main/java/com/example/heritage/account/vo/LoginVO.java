package com.example.heritage.account.vo;

import com.example.heritage.account.entity.Account;
import com.example.heritage.account.enums.AccountRole;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 登录成功返回。
 *
 * <p>只回 accessToken，refreshToken 走 HttpOnly Cookie：
 * 前者要放进请求头，必须能被 JS 读到；后者不该被 JS 读到，否则 XSS 一旦成功就能长期接管账号。</p>
 *
 * <p>{@code permissions} 暂不返回，等权限码体系落地后再加，避免现在给一个空数组让前端写死。</p>
 */
@Schema(description = "登录结果")
public record LoginVO(

        @Schema(description = "访问令牌，放入 Authorization: Bearer 头", example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,

        @Schema(description = "令牌类型，恒为 Bearer", example = "Bearer")
        String tokenType,

        @Schema(description = "访问令牌有效期（秒）", example = "900")
        long expiresIn,

        @Schema(description = "账号 ID", example = "1")
        Long accountId,

        @Schema(description = "用户名", example = "admin")
        String username,

        @Schema(description = "角色", example = "ADMIN")
        AccountRole role
) {

    public static LoginVO of(Account account, String accessToken, long expiresIn) {
        return new LoginVO(accessToken, "Bearer", expiresIn,
                account.getId(), account.getUsername(), account.getRole());
    }
}
