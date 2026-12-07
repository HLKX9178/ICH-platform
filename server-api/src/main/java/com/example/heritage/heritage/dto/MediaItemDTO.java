package com.example.heritage.heritage.dto;

import com.example.heritage.heritage.enums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 媒体项。整组提交，服务端做全量替换。
 */
@Schema(description = "项目媒体项")
public record MediaItemDTO(

        @Schema(description = "类型", example = "IMAGE")
        @NotNull(message = "请选择媒体类型")
        MediaType mediaType,

        @Schema(description = "相对路径，必须来自上传接口", example = "/files/heritage/image/20261207/a.jpg")
        @NotBlank(message = "媒体地址不能为空")
        @Size(max = 500, message = "地址过长")
        String url,

        @Schema(description = "标题", example = "双面绣·猫")
        @Size(max = 100, message = "标题不能超过 100 个字符")
        String title,

        @Schema(description = "排序值，越小越靠前", example = "0")
        @Min(value = 0, message = "排序值不能为负")
        Integer sortOrder
) {
}
