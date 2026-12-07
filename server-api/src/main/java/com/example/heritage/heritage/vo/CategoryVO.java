package com.example.heritage.heritage.vo;

import com.example.heritage.common.enums.EnableStatus;
import com.example.heritage.heritage.entity.HeritageCategory;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 门类，前台当字典用，后台当列表项用。
 */
@Schema(description = "非遗门类")
public record CategoryVO(

        @Schema(description = "ID", example = "1")
        Long id,

        @Schema(description = "名称", example = "传统技艺")
        String name,

        @Schema(description = "图标", example = "embroidery")
        String icon,

        @Schema(description = "排序值", example = "10")
        Integer sortOrder,

        @Schema(description = "状态", example = "ENABLED")
        EnableStatus status,

        @Schema(description = "说明")
        String description
) {

    public static CategoryVO from(HeritageCategory entity) {
        return new CategoryVO(entity.getId(), entity.getName(), entity.getIcon(),
                entity.getSortOrder(), entity.getStatus(), entity.getDescription());
    }
}
