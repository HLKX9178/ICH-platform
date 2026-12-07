package com.example.heritage.work.vo;

import com.example.heritage.work.entity.WorkImage;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "作品图片")
public record WorkImageVO(

        @Schema(description = "图片 ID", example = "1")
        Long id,

        @Schema(description = "图片地址", example = "/files/demo/work-suxiu-cat-1.jpg")
        String url,

        @Schema(description = "图片说明", example = "正面·卧猫")
        String caption,

        @Schema(description = "排序值", example = "0")
        Integer sortOrder
) {

    public static WorkImageVO from(WorkImage image) {
        return new WorkImageVO(image.getId(), image.getUrl(), image.getCaption(), image.getSortOrder());
    }
}
