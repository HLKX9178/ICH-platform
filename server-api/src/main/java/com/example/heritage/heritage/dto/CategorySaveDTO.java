package com.example.heritage.heritage.dto;

import com.example.heritage.common.enums.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 新增 / 修改门类。两者字段一致，用同一个 DTO。
 */
@Schema(description = "保存门类")
public record CategorySaveDTO(

        @Schema(description = "门类名称", example = "传统技艺")
        @NotBlank(message = "请填写门类名称")
        @Size(max = 50, message = "名称不能超过 50 个字符")
        String name,

        @Schema(description = "图标相对路径或图标名", example = "embroidery")
        @Size(max = 255, message = "图标地址过长")
        String icon,

        @Schema(description = "排序值，越小越靠前", example = "10")
        @Min(value = 0, message = "排序值不能为负")
        @Max(value = 9999, message = "排序值过大")
        Integer sortOrder,

        @Schema(description = "说明", example = "刺绣、陶瓷、木作等手工技艺")
        @Size(max = 500, message = "说明不能超过 500 字")
        String description,

        @Schema(description = "状态，不传默认启用", example = "ENABLED")
        EnableStatus status
) {
}
