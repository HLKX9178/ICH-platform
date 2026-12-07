package com.example.heritage.heritage.dto;

import com.example.heritage.heritage.enums.PublishStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 项目上下架。
 */
@Schema(description = "变更项目发布状态")
public record ProjectStatusDTO(

        @Schema(description = "目标状态；PUBLISHED 才会出现在前台", example = "PUBLISHED")
        @NotNull(message = "请选择发布状态")
        PublishStatus publishStatus
) {
}
