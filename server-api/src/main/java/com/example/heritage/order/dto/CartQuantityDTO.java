package com.example.heritage.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 修改购物车数量。传 0 不放行，要删除请调删除接口——
 * 让"0"同时表示"删除"会让前端少一个按钮却多一处判断。
 */
@Schema(description = "修改购物车数量")
public record CartQuantityDTO(

        @Schema(description = "数量", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请填写数量")
        @Min(value = 1, message = "数量至少为 1")
        @Max(value = 99, message = "单次最多 99 件")
        Integer quantity
) {
}
