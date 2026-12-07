package com.example.heritage.account.dto;

import com.example.heritage.common.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 个人资料更新入参。
 *
 * <p>所有字段都可空：这是"部分更新"语义，前端只提交改动的字段即可。
 * 但空值不会把已有值清掉——真需要清空时前端传空字符串。</p>
 */
@Schema(description = "更新个人资料")
public record ProfileUpdateDTO(

        @Schema(description = "昵称", example = "爱看展的小王")
        @Size(max = 50, message = "昵称不能超过 50 个字符")
        String nickname,

        @Schema(description = "头像相对路径", example = "/files/account/avatar/20261207/abc.jpg")
        @Size(max = 255, message = "头像地址过长")
        String avatar,

        @Schema(description = "手机号", example = "13800138000")
        @Pattern(regexp = AccountRules.PHONE_REGEX, message = AccountRules.PHONE_MESSAGE)
        String phone,

        @Schema(description = "邮箱", example = "wang@example.com")
        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱过长")
        String email,

        @Schema(description = "性别", example = "FEMALE")
        Gender gender,

        @Schema(description = "地区编码", example = "330100")
        @Size(max = 20, message = "地区编码不能超过 20 个字符")
        String regionCode
) {
}
