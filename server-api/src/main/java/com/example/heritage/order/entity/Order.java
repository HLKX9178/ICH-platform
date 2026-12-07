package com.example.heritage.order.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.order.enums.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 订单。
 *
 * <p>一个订单只含一位传承人的商品：下单时若购物车里跨了多个传承人，直接拒绝并提示分开下单。
 * 这样"发货"这个动作才有唯一的责任主体——一单多商家时，谁点发货都说不清。</p>
 *
 * <p>收货人信息是快照，不从地址簿实时关联：用户改地址不该改变已下单订单的收货地。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

    @Column(name = "order_no", nullable = false, length = 32)
    private String orderNo;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "inheritor_id", nullable = false)
    private Long inheritorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "item_count", nullable = false)
    private Integer itemCount;

    @Column(name = "receiver_name", nullable = false, length = 50)
    private String receiverName;

    @Column(name = "receiver_phone", nullable = false, length = 20)
    private String receiverPhone;

    @Column(name = "region_text", nullable = false, length = 100)
    private String regionText;

    @Column(name = "receiver_address", nullable = false, length = 200)
    private String receiverAddress;

    @Column(length = 200)
    private String remark;

    /** 支付截止时间；定时任务据此自动取消，见 OrderTimeoutTask */
    @Column(name = "expire_at", nullable = false)
    private Instant expireAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "shipped_at")
    private Instant shippedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancel_reason", length = 100)
    private String cancelReason;

    @Column(name = "tracking_no", length = 50)
    private String trackingNo;
}
