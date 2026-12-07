package com.example.heritage.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * 发货。
 *
 * <p>运单号可选：做的是"标记已发货"，不接物流公司接口。
 * 若强制填单号，演示时只能编一串假数字，反而误导。</p>
 */
@Schema(description = "订单发货")
public record OrderShipDTO(

        @Schema(description = "运单号，可不填", example = "SF1234567890")
        @Size(max = 50, message = "运单号最多 50 字符")
        String trackingNo
) {
}
