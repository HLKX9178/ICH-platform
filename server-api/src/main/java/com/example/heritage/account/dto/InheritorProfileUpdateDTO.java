package com.example.heritage.account.dto;

import com.example.heritage.common.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * 传承人更新自己的档案。
 *
 * <p>已通过的档案被修改后会退回 `PENDING` 重新审核：
 * 档案是对外展示的权威信息，允许"审完再偷偷改"等于审核形同虚设。</p>
 */
@Schema(description = "更新传承人档案")
public record InheritorProfileUpdateDTO(

        @Schema(description = "真实姓名", example = "陈守拙")
        @NotBlank(message = "请填写真实姓名")
        @Size(max = 50, message = "姓名不能超过 50 个字符")
        String realName,

        @Schema(description = "性别", example = "MALE")
        Gender gender,

        @Schema(description = "出生日期", example = "1968-03-12")
        @Past(message = "出生日期不能晚于今天")
        LocalDate birthDate,

        @Schema(description = "所在地区编码", example = "330100")
        @Size(max = 20, message = "地区编码不能超过 20 个字符")
        String regionCode,

        @Schema(description = "从艺年限", example = "40")
        @Min(value = 0, message = "从艺年限不能为负")
        @Max(value = 90, message = "从艺年限不合常理")
        Integer practiceYears,

        @Schema(description = "从艺经历", example = "自少年随父学艺，专攻平针与套针。")
        @Size(max = 2000, message = "从艺经历不能超过 2000 字")
        String bio,

        @Schema(description = "荣誉", example = "省级非遗代表性传承人")
        @Size(max = 2000, message = "荣誉不能超过 2000 字")
        String honors,

        @Schema(description = "流派", example = "苏绣·平针")
        @Size(max = 50, message = "流派不能超过 50 个字符")
        String styleSchool,

        @Schema(description = "头像相对路径")
        @Size(max = 255, message = "头像地址过长")
        String avatar,

        @Schema(description = "领域标签码，整组替换", example = "[\"EMBROIDERY\",\"FOLK_ART\"]")
        List<@Size(max = 30) String> fieldCodes
) {
}
