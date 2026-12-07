package com.example.heritage.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 登录入参。
 *
 * <p>密码只做非空与长度校验，不校验复杂度：校验复杂度是注册和改密的事，
 * 登录时拦"密码格式不对"只会让用户困惑，还会泄漏密码策略。</p>
 */
@Schema(description = "登录入参")
public record LoginDTO(

        @Schema(description = "用户名", example = "admin")
        @NotBlank(message = "请输入用户名")
        @Size(max = 50, message = "用户名不能超过 50 个字符")
        String username,

        @Schema(description = "密码", example = "Admin@123456")
        @NotBlank(message = "请输入密码")
        @Size(max = 64, message = "密码不能超过 64 个字符")
        String password
) {
}
