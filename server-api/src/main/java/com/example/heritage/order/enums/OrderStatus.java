package com.example.heritage.order.enums;

import lombok.Getter;

/**
 * 订单状态。
 *
 * <pre>
 * PENDING_PAYMENT ──支付──► PAID ──发货──► SHIPPED ──确认收货──► COMPLETED
 *        │
 *        └──用户取消 / 超时──────────► CANCELLED
 * </pre>
 *
 * <p>不设"已退款"：本期不做退款流程（见技术方案 §13），
 * 与其留一个永远不流转的状态，不如老实不做。</p>
 */
@Getter
public enum OrderStatus {

    PENDING_PAYMENT("待支付"),
    PAID("已支付"),
    SHIPPED("已发货"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }
}
