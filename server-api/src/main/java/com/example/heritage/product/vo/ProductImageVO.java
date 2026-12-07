package com.example.heritage.product.vo;

import com.example.heritage.product.entity.ProductImage;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "商品图片")
public record ProductImageVO(

        @Schema(description = "图片 ID", example = "1")
        Long id,

        @Schema(description = "图片地址")
        String url,

        @Schema(description = "图片说明", example = "正面·缠枝莲")
        String caption,

        @Schema(description = "排序值", example = "0")
        Integer sortOrder
) {

    public static ProductImageVO from(ProductImage image) {
        return new ProductImageVO(image.getId(), image.getUrl(), image.getCaption(), image.getSortOrder());
    }
}
