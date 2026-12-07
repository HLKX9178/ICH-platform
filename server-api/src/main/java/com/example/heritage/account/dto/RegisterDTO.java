package com.example.heritage.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 普通用户注册入参。
 */
@Schema(description = "普通用户注册")
public record RegisterDTO(

        @Schema(description = "用户名，4–20 位字母数字下划线", example = "user02")
        @NotBlank(message = "请输入用户名")
        @Pattern(regexp = AccountRules.USERNAME_REGEX, message = AccountRules.USERNAME_MESSAGE)
        String username,

        @Schema(description = "密码，8–20 位且含字母与数字", example = "User@123456")
        @NotBlank(message = "请输入密码")
        @Pattern(regexp = AccountRules.PASSWORD_REGEX, message = AccountRules.PASSWORD_MESSAGE)
        String password,

        @Schema(description = "昵称，不填默认与用户名相同", example = "爱看展的小王")
        @Size(max = 50, message = "昵称不能超过 50 个字符")
        String nickname
) {
}
