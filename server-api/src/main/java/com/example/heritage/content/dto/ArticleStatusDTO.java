package com.example.heritage.content.dto;

import com.example.heritage.common.enums.PublishStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 资讯发布状态变更。
 */
@Schema(description = "变更资讯发布状态")
public record ArticleStatusDTO(

        @Schema(description = "目标状态；PUBLISHED 才会出现在前台", example = "PUBLISHED",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择发布状态")
        PublishStatus publishStatus
) {
}
