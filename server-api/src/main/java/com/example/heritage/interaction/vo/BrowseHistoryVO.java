package com.example.heritage.interaction.vo;

import com.example.heritage.interaction.entity.BrowseHistory;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.service.InteractionTargetResolver.TargetInfo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 浏览记录条目。
 *
 * <p>{@code viewedAt} 是最近一次浏览时间（库里是 {@code updated_at}），
 * 不是首次浏览时间 —— 列表按它倒序才有"最近看过"的语义。</p>
 */
@Schema(description = "浏览记录条目")
public record BrowseHistoryVO(

        @Schema(description = "记录 ID", example = "1")
        Long id,

        @Schema(description = "对象类型", example = "PROJECT")
        BusinessType businessType,

        @Schema(description = "对象类型中文", example = "非遗项目")
        String businessTypeLabel,

        @Schema(description = "对象 ID", example = "1")
        Long businessId,

        @Schema(description = "对象标题；已下架时为 null", example = "苏绣")
        String title,

        @Schema(description = "对象封面；已下架时为 null")
        String cover,

        @Schema(description = "对象当前是否仍可见", example = "true")
        boolean available,

        @Schema(description = "首次浏览时间", example = "2026-12-05T10:00:00+08:00")
        Instant createdAt,

        @Schema(description = "最近浏览时间", example = "2026-12-07T18:00:00+08:00")
        Instant viewedAt
) {

    public static BrowseHistoryVO of(BrowseHistory history, TargetInfo target) {
        return new BrowseHistoryVO(history.getId(), history.getBusinessType(),
                history.getBusinessType().label(), history.getBusinessId(),
                target == null ? null : target.title(), target == null ? null : target.cover(),
                target != null && target.available(), history.getCreatedAt(), history.getUpdatedAt());
    }
}
