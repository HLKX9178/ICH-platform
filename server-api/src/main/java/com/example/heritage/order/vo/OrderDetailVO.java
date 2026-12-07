package com.example.heritage.order.vo;

import com.example.heritage.heritage.vo.InheritorBriefVO;
import com.example.heritage.order.entity.Order;
import com.example.heritage.order.enums.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 订单详情。
 *
 * <p>时间字段按阶段给出（下单/支付/发货/完成/取消），前端按状态取对应那个显示即可，
 * 不需要靠 {@code status} 猜"当前阶段的时间是哪一个"。</p>
 */
@Schema(description = "订单详情")
public record OrderDetailVO(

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

        @Schema(description = "卖家")
        InheritorBriefVO inheritor,

        @Schema(description = "收货人", example = "张三")
        String receiverName,

        @Schema(description = "联系电话", example = "13800000000")
        String receiverPhone,

        @Schema(description = "地区文本", example = "浙江省 杭州市 西湖区")
        String regionText,

        @Schema(description = "详细地址", example = "文三路 100 号 3 幢 501")
        String receiverAddress,

        @Schema(description = "买家留言")
        String remark,

        @Schema(description = "明细")
        List<OrderItemVO> items,

        @Schema(description = "支付截止时间", example = "2026-12-07T19:15:30+08:00")
        Instant expireAt,

        @Schema(description = "支付时间")
        Instant paidAt,

        @Schema(description = "发货时间")
        Instant shippedAt,

        @Schema(description = "完成时间")
        Instant completedAt,

        @Schema(description = "取消时间")
        Instant cancelledAt,

        @Schema(description = "取消原因", example = "超时未支付")
        String cancelReason,

        @Schema(description = "运单号")
        String trackingNo,

        @Schema(description = "下单时间", example = "2026-12-07T18:45:30+08:00")
        Instant createdAt
) {

    public static OrderDetailVO of(Order order, InheritorBriefVO inheritor, List<OrderItemVO> items) {
        return new OrderDetailVO(order.getId(), order.getOrderNo(), order.getStatus(),
                order.getStatus().getLabel(), order.getTotalAmount(), order.getItemCount(), inheritor,
                order.getReceiverName(), order.getReceiverPhone(), order.getRegionText(),
                order.getReceiverAddress(), order.getRemark(), items, order.getExpireAt(),
                order.getPaidAt(), order.getShippedAt(), order.getCompletedAt(), order.getCancelledAt(),
                order.getCancelReason(), order.getTrackingNo(), order.getCreatedAt());
    }
}
