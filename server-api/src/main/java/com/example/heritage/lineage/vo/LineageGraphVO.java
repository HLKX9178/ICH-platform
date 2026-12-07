package com.example.heritage.lineage.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 师承星图数据。
 *
 * <p>{@code nodes + links} 直接喂给 ECharts 的 graph 系列；
 * {@code masters / apprentices} 是直接关系（只有一层），供详情页侧栏做
 * "师从 1 人 · 授徒 2 人"这类文案——从 nodes 里反推会把隔代的人也带进来。</p>
 *
 * @param depth 实际展开的层数，传入值超过上限时会被截断，前端据此提示"已展开全部"
 */
@Schema(description = "师承星图")
public record LineageGraphVO(

        @Schema(description = "中心节点档案 ID", example = "1")
        Long centerId,

        @Schema(description = "实际展开层数", example = "2")
        int depth,

        @Schema(description = "节点集合")
        List<LineageNodeVO> nodes,

        @Schema(description = "连线集合，source 为师父、target 为徒弟")
        List<LineageLinkVO> links,

        @Schema(description = "直接师父（一层）")
        List<LineageNodeVO> masters,

        @Schema(description = "直接徒弟（一层）")
        List<LineageNodeVO> apprentices
) {
}
