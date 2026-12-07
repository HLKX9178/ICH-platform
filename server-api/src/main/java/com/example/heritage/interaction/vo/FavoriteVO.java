package com.example.heritage.interaction.vo;

import com.example.heritage.interaction.entity.Favorite;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.service.InteractionTargetResolver.TargetInfo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 收藏条目。
 *
 * <p>{@code title} / {@code cover} 由服务端在查询时补齐，不指望前端拿 ID 再逐个查：
 * 我的收藏页一屏十条，让前端发十个请求是没必要的。</p>
 *
 * <p>{@code available=false} 表示对象已下架或被删。记录仍然返回，
 * 让用户自己决定要不要取消收藏，而不是替他悄悄抹掉。</p>
 */
@Schema(description = "收藏条目")
public record FavoriteVO(

        @Schema(description = "收藏记录 ID，取消收藏时用它", example = "1")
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

        @Schema(description = "收藏时间", example = "2026-12-07T18:00:00+08:00")
        Instant createdAt
) {

    public static FavoriteVO of(Favorite favorite, TargetInfo target) {
        return new FavoriteVO(favorite.getId(), favorite.getBusinessType(),
                favorite.getBusinessType().label(), favorite.getBusinessId(),
                target == null ? null : target.title(), target == null ? null : target.cover(),
                target != null && target.available(), favorite.getCreatedAt());
    }
}
