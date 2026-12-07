package com.example.heritage.lineage.vo;

import com.example.heritage.account.entity.InheritorProfile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 星图节点。
 *
 * <p>字段刻意保持扁平（{@code id / name / styleSchool}），
 * 与 ECharts graph 的 {@code data} 项一一对应，前端不需要二次映射。</p>
 */
@Schema(description = "师承星图节点")
public record LineageNodeVO(

        @Schema(description = "传承人档案 ID，即 links 的 source/target", example = "1")
        Long id,

        @Schema(description = "真实姓名", example = "陈守拙")
        String name,

        @Schema(description = "流派", example = "苏绣·平针")
        String styleSchool,

        @Schema(description = "头像")
        String avatar,

        @Schema(description = "地区编码", example = "320500")
        String regionCode
) {

    public static LineageNodeVO from(InheritorProfile profile) {
        return new LineageNodeVO(profile.getId(), profile.getRealName(),
                profile.getStyleSchool(), profile.getAvatar(), profile.getRegionCode());
    }
}
