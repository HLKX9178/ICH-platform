package com.example.heritage.interaction.dto;

import com.example.heritage.interaction.enums.BusinessType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * 收藏 / 取消收藏的入参。
 *
 * <p>用 (类型, ID) 定位而不是"收藏记录 ID"：详情页拿到的就是这两个值，
 * 不用先查一次"我收藏过没有"才知道该调哪个接口。</p>
 */
@Schema(description = "收藏对象")
public record FavoriteDTO(

        @Schema(description = "对象类型", example = "PROJECT",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择收藏对象类型")
        BusinessType businessType,

        @Schema(description = "对象 ID", example = "1",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择收藏对象")
        @Positive(message = "对象 ID 必须为正数")
        Long businessId
) {
}
