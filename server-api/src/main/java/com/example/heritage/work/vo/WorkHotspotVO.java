package com.example.heritage.work.vo;

import com.example.heritage.work.entity.WorkHotspot;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * 热点出参。
 *
 * <p>百分比以 {@link BigDecimal} 返回，保留两位小数，序列化成 {@code 42.50} 这样的数字，
 * 而不是字符串——前端要拿它直接算 {@code left: x + '%'}。</p>
 */
@Schema(description = "作品热点")
public record WorkHotspotVO(

        @Schema(description = "热点 ID", example = "1")
        Long id,

        @Schema(description = "水平位置百分比", example = "42.50")
        BigDecimal xPercent,

        @Schema(description = "垂直位置百分比", example = "38.00")
        BigDecimal yPercent,

        @Schema(description = "标题", example = "猫眼·接针")
        String title,

        @Schema(description = "讲解内容")
        String description,

        @Schema(description = "排序值", example = "0")
        Integer sortOrder
) {

    public static WorkHotspotVO from(WorkHotspot hotspot) {
        return new WorkHotspotVO(hotspot.getId(), hotspot.getXPercent(), hotspot.getYPercent(),
                hotspot.getTitle(), hotspot.getDescription(), hotspot.getSortOrder());
    }
}
