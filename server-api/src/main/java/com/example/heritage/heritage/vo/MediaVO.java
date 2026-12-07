package com.example.heritage.heritage.vo;

import com.example.heritage.heritage.entity.HeritageMedia;
import com.example.heritage.heritage.enums.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 项目媒体。
 */
@Schema(description = "项目媒体")
public record MediaVO(

        @Schema(description = "类型", example = "IMAGE")
        MediaType mediaType,

        @Schema(description = "相对路径")
        String url,

        @Schema(description = "标题")
        String title,

        @Schema(description = "排序值")
        Integer sortOrder
) {

    public static MediaVO from(HeritageMedia entity) {
        return new MediaVO(entity.getMediaType(), entity.getUrl(), entity.getTitle(), entity.getSortOrder());
    }
}
