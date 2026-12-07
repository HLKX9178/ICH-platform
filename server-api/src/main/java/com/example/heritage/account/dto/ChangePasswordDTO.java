package com.example.heritage.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 修改自己的密码。
 *
 * <p>必须校验旧密码：否则一旦 access token 被临时拿到（比如共用电脑没退出），
 * 攻击者可以一步改密把真正的用户锁在门外。</p>
 */
@Schema(description = "修改密码")
public record ChangePasswordDTO(

        @Schema(description = "当前密码", example = "Admin@123456")
        @NotBlank(message = "请输入当前密码")
        @Size(max = 64, message = "密码过长")
        String oldPassword,

        @Schema(description = "新密码，8–20 位且含字母与数字", example = "NewPass@2026")
        @NotBlank(message = "请输入新密码")
        @Pattern(regexp = AccountRules.PASSWORD_REGEX, message = AccountRules.PASSWORD_MESSAGE)
        String newPassword
) {
}
