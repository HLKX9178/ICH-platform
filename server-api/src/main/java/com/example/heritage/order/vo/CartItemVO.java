package com.example.heritage.order.vo;

import com.example.heritage.common.enums.AuditStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * 购物车条目。
 *
 * <p>带上商品的**实时**价格、库存与状态，而不是加入时的快照：
 * 购物车是"我还想买"的意图，必须反映此刻能不能买。
 * 失效条目用 {@code valid=false} 标出，前端置灰并给出原因，而不是直接从列表里抹掉——
 * 用户会以为是自己误删了。</p>
 */
@Schema(description = "购物车条目")
public record CartItemVO(

        @Schema(description = "条目 ID", example = "1")
        Long id,

        @Schema(description = "商品 ID", example = "1")
        Long productId,

        @Schema(description = "商品名称", example = "苏绣·缠枝莲团扇")
        String productName,

        @Schema(description = "商品封面")
        String productCover,

        @Schema(description = "当前单价", example = "268.00")
        BigDecimal price,

        @Schema(description = "当前库存", example = "12")
        Integer stock,

        @Schema(description = "数量", example = "2")
        Integer quantity,

        @Schema(description = "小计", example = "536.00")
        BigDecimal subtotal,

        @Schema(description = "作者档案 ID", example = "1")
        Long inheritorId,

        @Schema(description = "作者姓名", example = "陈守拙")
        String inheritorName,

        @Schema(description = "审核状态", example = "PASSED")
        AuditStatus auditStatus,

        @Schema(description = "是否上架", example = "true")
        Boolean onShelf,

        @Schema(description = "是否可结算", example = "true")
        Boolean valid,

        @Schema(description = "不可结算的原因", example = "库存不足")
        String invalidReason
) {
}
