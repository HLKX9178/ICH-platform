package com.example.heritage.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 加入购物车。
 *
 * <p>数量上限 99：不是防攻击，是防误操作——一个用户手滑输入 9999 会直接卡住库存，
 * 想买多件应当走企业采购流程而不是购物车。</p>
 */
@Schema(description = "加入购物车")
public record CartAddDTO(

        @Schema(description = "商品 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择商品")
        Long productId,

        @Schema(description = "数量", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请填写数量")
        @Min(value = 1, message = "数量至少为 1")
        @Max(value = 99, message = "单次最多 99 件")
        Integer quantity
) {
}
