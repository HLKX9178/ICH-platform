package com.example.heritage.lineage.vo;

import com.example.heritage.lineage.entity.LineageRelation;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 后台关系列表项：带上双方姓名，避免管理员对着一串 ID 猜是谁。
 */
@Schema(description = "师承关系")
public record LineageRelationVO(

        @Schema(description = "关系 ID", example = "1")
        Long id,

        @Schema(description = "师父档案 ID", example = "1")
        Long masterId,

        @Schema(description = "师父姓名", example = "陈守拙")
        String masterName,

        @Schema(description = "徒弟档案 ID", example = "2")
        Long apprenticeId,

        @Schema(description = "徒弟姓名", example = "沈青禾")
        String apprenticeName,

        @Schema(description = "拜师年份", example = "2012")
        Integer startYear,

        @Schema(description = "关系备注")
        String relationNote,

        @Schema(description = "登记时间", example = "2026-12-07T17:20:00+08:00")
        Instant createdAt
) {

    public static LineageRelationVO of(LineageRelation relation, String masterName, String apprenticeName) {
        return new LineageRelationVO(relation.getId(), relation.getMasterId(), masterName,
                relation.getApprenticeId(), apprenticeName, relation.getStartYear(),
                relation.getRelationNote(), relation.getCreatedAt());
    }
}
