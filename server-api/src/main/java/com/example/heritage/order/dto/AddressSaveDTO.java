package com.example.heritage.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 收货地址保存。
 *
 * <p>电话只校验长度与字符类型，不做运营商号段校验：演示数据里常有座机与虚拟号，
 * 号段校验会把合法地址判错。</p>
 */
@Schema(description = "收货地址保存")
public record AddressSaveDTO(

        @Schema(description = "收货人", example = "张三", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请填写收货人")
        @Size(max = 50, message = "收货人最多 50 字")
        String receiverName,

        @Schema(description = "联系电话", example = "13800000000", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请填写联系电话")
        @Pattern(regexp = "^[0-9+\\- ]{6,20}$", message = "联系电话格式不正确")
        String phone,

        @Schema(description = "地区编码", example = "330100")
        @Size(max = 20, message = "地区编码最多 20 字符")
        String regionCode,

        @Schema(description = "地区文本", example = "浙江省 杭州市 西湖区",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请填写所在地区")
        @Size(max = 100, message = "地区最多 100 字")
        String regionText,

        @Schema(description = "详细地址", example = "文三路 100 号 3 幢 501",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请填写详细地址")
        @Size(max = 200, message = "详细地址最多 200 字")
        String detail,

        @Schema(description = "是否设为默认地址", example = "true")
        Boolean isDefault
) {
}
