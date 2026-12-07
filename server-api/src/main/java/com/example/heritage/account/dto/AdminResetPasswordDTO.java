package com.example.heritage.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 管理员重置他人密码。
 *
 * <p>由管理员**输入**新密码，而不是系统生成固定值：
 * 固定初始密码（课程版是 `123456789`）等于给所有账号配同一把钥匙。</p>
 */
@Schema(description = "管理员重置密码")
public record AdminResetPasswordDTO(

        @Schema(description = "新密码，8–20 位且含字母与数字", example = "Reset@2026")
        @NotBlank(message = "请输入新密码")
        @Pattern(regexp = AccountRules.PASSWORD_REGEX, message = AccountRules.PASSWORD_MESSAGE)
        String newPassword
) {
}
