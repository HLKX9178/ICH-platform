package com.example.heritage.account.dto;

import com.example.heritage.common.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * 传承人入驻申请入参。
 *
 * <p>一次提交同时创建账号与档案：分两步做（先注册再补资料）会让"注册了但没提交申请"的
 * 半成品账号堆在库里，管理端还得单独清理。</p>
 */
@Schema(description = "传承人入驻申请")
public record InheritorRegisterDTO(

        @Schema(description = "用户名，4–20 位字母数字下划线", example = "inheritor02")
        @NotBlank(message = "请输入用户名")
        @Pattern(regexp = AccountRules.USERNAME_REGEX, message = AccountRules.USERNAME_MESSAGE)
        String username,

        @Schema(description = "密码，8–20 位且含字母与数字", example = "Inherit@123456")
        @NotBlank(message = "请输入密码")
        @Pattern(regexp = AccountRules.PASSWORD_REGEX, message = AccountRules.PASSWORD_MESSAGE)
        String password,

        @Schema(description = "真实姓名", example = "周慕云")
        @NotBlank(message = "请填写真实姓名")
        @Size(max = 50, message = "姓名不能超过 50 个字符")
        String realName,

        @Schema(description = "性别", example = "FEMALE")
        Gender gender,

        @Schema(description = "出生日期，不能是未来", example = "1975-06-01")
        @Past(message = "出生日期不能晚于今天")
        LocalDate birthDate,

        @Schema(description = "所在地区编码", example = "330100")
        @Size(max = 20, message = "地区编码不能超过 20 个字符")
        String regionCode,

        @Schema(description = "从艺年限", example = "30")
        @Min(value = 0, message = "从艺年限不能为负")
        @Max(value = 90, message = "从艺年限不合常理")
        Integer practiceYears,

        @Schema(description = "从艺经历", example = "十六岁随母习艺，专攻双面绣。")
        @Size(max = 2000, message = "从艺经历不能超过 2000 字")
        String bio,

        @Schema(description = "领域标签码，可多选", example = "[\"EMBROIDERY\"]")
        List<@NotNull @Size(max = 30) String> fieldCodes
) {
}
