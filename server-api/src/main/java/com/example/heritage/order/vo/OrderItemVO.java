package com.example.heritage.order.vo;

import com.example.heritage.order.entity.OrderItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "订单明细项")
public record OrderItemVO(

        @Schema(description = "明细 ID", example = "1")
        Long id,

        @Schema(description = "商品 ID", example = "1")
        Long productId,

        @Schema(description = "下单时的商品名", example = "苏绣·缠枝莲团扇")
        String productName,

        @Schema(description = "下单时的封面")
        String productCover,

        @Schema(description = "下单时的单价", example = "268.00")
        BigDecimal price,

        @Schema(description = "数量", example = "2")
        Integer quantity,

        @Schema(description = "小计", example = "536.00")
        BigDecimal subtotal
) {

    public static OrderItemVO from(OrderItem item) {
        return new OrderItemVO(item.getId(), item.getProductId(), item.getProductName(),
                item.getProductCover(), item.getPrice(), item.getQuantity(), item.getSubtotal());
    }
}
