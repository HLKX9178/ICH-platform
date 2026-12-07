package com.example.heritage.lineage.vo;

import com.example.heritage.lineage.entity.LineageRelation;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 星图连线：方向是"师父 → 徒弟"，前端画箭头用它区分上下代。
 */
@Schema(description = "师承星图连线")
public record LineageLinkVO(

        @Schema(description = "师父档案 ID", example = "1")
        Long source,

        @Schema(description = "徒弟档案 ID", example = "2")
        Long target,

        @Schema(description = "拜师年份", example = "2012")
        Integer startYear,

        @Schema(description = "关系备注")
        String relationNote
) {

    public static LineageLinkVO from(LineageRelation relation) {
        return new LineageLinkVO(relation.getMasterId(), relation.getApprenticeId(),
                relation.getStartYear(), relation.getRelationNote());
    }
}
