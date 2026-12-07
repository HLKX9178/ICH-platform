package com.example.heritage.heritage.vo;

import com.example.heritage.account.entity.InheritorProfile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 项目详情里的传承人摘要。
 *
 * <p>只给必要的四项：详情页这一块是"人头 + 名字 + 流派"，
 * 返回整份档案会带上从艺经历、荣誉等大字段，白白撑大响应体。</p>
 */
@Schema(description = "传承人摘要")
public record InheritorBriefVO(

        @Schema(description = "传承人档案 ID", example = "1")
        Long id,

        @Schema(description = "真实姓名", example = "陈守拙")
        String realName,

        @Schema(description = "流派", example = "苏绣·平针")
        String styleSchool,

        @Schema(description = "头像")
        String avatar
) {

    public static InheritorBriefVO from(InheritorProfile profile) {
        return new InheritorBriefVO(profile.getId(), profile.getRealName(),
                profile.getStyleSchool(), profile.getAvatar());
    }
}
