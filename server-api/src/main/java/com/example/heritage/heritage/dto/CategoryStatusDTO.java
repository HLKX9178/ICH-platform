package com.example.heritage.heritage.dto;

import com.example.heritage.common.enums.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 启用 / 停用门类。
 */
@Schema(description = "变更门类状态")
public record CategoryStatusDTO(

        @Schema(description = "目标状态", example = "DISABLED")
        @NotNull(message = "请选择状态")
        EnableStatus status
) {
}
