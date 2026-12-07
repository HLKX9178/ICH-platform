package com.example.heritage.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 上架 / 下架。
 *
 * <p>单独一个接口而不是并进保存：上架是"我要卖"的动作，保存是"改资料"的动作。
 * 混合后每次改错别字都得重新提交一次上架状态，容易误下架。</p>
 */
@Schema(description = "商品上下架")
public record ProductShelfDTO(

        @Schema(description = "true 上架，false 下架", example = "true",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择上架或下架")
        Boolean onShelf
) {
}
