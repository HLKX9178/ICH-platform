package com.example.heritage.order.vo;

import com.example.heritage.order.entity.Address;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "收货地址")
public record AddressVO(

        @Schema(description = "地址 ID", example = "1")
        Long id,

        @Schema(description = "收货人", example = "张三")
        String receiverName,

        @Schema(description = "联系电话", example = "13800000000")
        String phone,

        @Schema(description = "地区编码", example = "330100")
        String regionCode,

        @Schema(description = "地区文本", example = "浙江省 杭州市 西湖区")
        String regionText,

        @Schema(description = "详细地址", example = "文三路 100 号 3 幢 501")
        String detail,

        @Schema(description = "是否默认", example = "true")
        Boolean isDefault
) {

    public static AddressVO from(Address address) {
        return new AddressVO(address.getId(), address.getReceiverName(), address.getPhone(),
                address.getRegionCode(), address.getRegionText(), address.getDetail(), address.getIsDefault());
    }
}
