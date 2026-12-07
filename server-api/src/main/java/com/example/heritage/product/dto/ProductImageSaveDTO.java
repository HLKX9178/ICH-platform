package com.example.heritage.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 商品图集整组保存，与作品图集同一套约定：顺序即展示顺序，传空数组表示清空。
 */
@Schema(description = "商品图集保存")
public record ProductImageSaveDTO(

        @Schema(description = "图片列表")
        @Valid
        List<Item> items
) {

    @Schema(description = "单张图片")
    public record Item(

            @Schema(description = "图片地址", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank(message = "图片地址不能为空")
            @Size(max = 500, message = "图片地址最多 500 字符")
            String url,

            @Schema(description = "图片说明")
            @Size(max = 100, message = "图片说明最多 100 字")
            String caption,

            @Schema(description = "排序值，不传则按数组下标")
            Integer sortOrder
    ) {
    }
}
