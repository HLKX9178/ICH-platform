package com.example.heritage.interaction.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 收藏 / 关注的当前状态。
 *
 * <p>两个场景共用一个结构：{@code id} 是记录 ID（未收藏时为 null），
 * {@code active} 是"是否已收藏/已关注"。前端详情页只需一次请求就能决定
 * 按钮显示"收藏"还是"已收藏"，不用先拉整个列表再本地搜。</p>
 */
@Schema(description = "互动状态")
public record InteractionStateVO(

        @Schema(description = "记录 ID；未收藏/未关注时为 null", example = "1")
        Long id,

        @Schema(description = "是否已收藏/已关注", example = "true")
        boolean active
) {

    public static InteractionStateVO of(Long id) {
        return id == null ? new InteractionStateVO(null, false) : new InteractionStateVO(id, true);
    }
}
