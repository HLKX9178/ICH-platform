package com.example.heritage.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 下单。
 *
 * <p>只传购物车条目 ID，不传价格与数量：价格必须由后端按当前商品价重算，
 * 数量以购物车为准——否则前端改一个数字就能用一块钱买走两千块的绣品。</p>
 *
 * <p>勾选的条目若跨了多个传承人，会被拒绝并提示分开下单（一个订单只有一个发货方）。</p>
 */
@Schema(description = "创建订单")
public record OrderCreateDTO(

        @Schema(description = "收货地址 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择收货地址")
        Long addressId,

        @Schema(description = "购物车条目 ID 列表", example = "[1, 2]",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "请选择要结算的商品")
        @Size(max = 50, message = "单次最多结算 50 个条目")
        List<Long> cartItemIds,

        @Schema(description = "买家留言", example = "请用礼盒包装")
        @Size(max = 200, message = "留言最多 200 字")
        String remark
) {
}
