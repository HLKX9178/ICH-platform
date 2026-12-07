package com.example.heritage.interaction.vo;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.interaction.entity.Follow;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 关注条目。
 *
 * <p>展示名取 {@code realName} 而不是账号用户名：传承人主页对外露出的就是真名，
 * 关注列表要和主页一致，否则同一个人在两处叫两个名字。</p>
 */
@Schema(description = "关注条目")
public record FollowVO(

        @Schema(description = "关注记录 ID，取消关注时用它", example = "1")
        Long id,

        @Schema(description = "传承人档案 ID", example = "1")
        Long inheritorId,

        @Schema(description = "传承人姓名", example = "陈守拙")
        String realName,

        @Schema(description = "头像")
        String avatar,

        @Schema(description = "流派", example = "苏绣·平针")
        String styleSchool,

        @Schema(description = "荣誉", example = "国家级非遗代表性传承人")
        String honors,

        @Schema(description = "传承人是否仍可见（审核通过且未被删除）", example = "true")
        boolean available,

        @Schema(description = "关注时间", example = "2026-12-07T18:00:00+08:00")
        Instant createdAt
) {

    public static FollowVO of(Follow follow, InheritorProfile profile) {
        return new FollowVO(follow.getId(), follow.getInheritorId(),
                profile == null ? null : profile.getRealName(),
                profile == null ? null : profile.getAvatar(),
                profile == null ? null : profile.getStyleSchool(),
                profile == null ? null : profile.getHonors(),
                profile != null,
                follow.getCreatedAt());
    }
}
