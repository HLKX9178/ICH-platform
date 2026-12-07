package com.example.heritage.order.vo;

import com.example.heritage.order.entity.Order;
import com.example.heritage.order.enums.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 订单列表项。
 *
 * <p>带 {@code firstProductName/Cover}：列表只展示"买了什么"的第一件与共几件，
 * 不必把全部明细都取回来。前端要详情时再调详情接口。</p>
 *
 * <p>{@code expireAt} 供前端算倒计时，后端不返回剩余秒数——
 * 剩余时间会随时间流逝立刻失真，存一个绝对时间点才可靠。</p>
 */
@Schema(description = "订单列表项")
public record OrderListVO(

        @Schema(description = "订单 ID", example = "1")
        Long id,

        @Schema(description = "订单号", example = "ORD202612071845301234")
        String orderNo,

        @Schema(description = "状态", example = "PENDING_PAYMENT")
        OrderStatus status,

        @Schema(description = "状态中文", example = "待支付")
        String statusLabel,

        @Schema(description = "订单总额", example = "536.00")
        BigDecimal totalAmount,

        @Schema(description = "商品总件数", example = "2")
        Integer itemCount,

        @Schema(description = "卖家档案 ID", example = "1")
        Long inheritorId,

        @Schema(description = "卖家姓名", example = "陈守拙")
        String inheritorName,

        @Schema(description = "第一件商品名称", example = "苏绣·缠枝莲团扇")
        String firstProductName,

        @Schema(description = "第一件商品封面")
        String firstProductCover,

        @Schema(description = "下单时间", example = "2026-12-07T18:45:30+08:00")
        Instant createdAt,

        @Schema(description = "支付截止时间", example = "2026-12-07T19:15:30+08:00")
        Instant expireAt
) {

    public static OrderListVO of(Order order, String inheritorName,
                                 String firstProductName, String firstProductCover) {
        return new OrderListVO(order.getId(), order.getOrderNo(), order.getStatus(),
                order.getStatus().getLabel(), order.getTotalAmount(), order.getItemCount(),
                order.getInheritorId(), inheritorName, firstProductName, firstProductCover,
                order.getCreatedAt(), order.getExpireAt());
    }
}
