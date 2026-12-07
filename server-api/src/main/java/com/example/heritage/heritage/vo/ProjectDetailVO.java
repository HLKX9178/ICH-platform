package com.example.heritage.heritage.vo;

import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.enums.ProjectLevel;
import com.example.heritage.heritage.enums.PublishStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 项目详情。前台详情页与后台编辑页共用，后台多看到 {@code publishStatus}。
 */
@Schema(description = "非遗项目详情")
public record ProjectDetailVO(

        @Schema(description = "ID", example = "1")
        Long id,

        @Schema(description = "名称", example = "苏绣")
        String name,

        @Schema(description = "门类 ID", example = "1")
        Long categoryId,

        @Schema(description = "门类名称", example = "传统技艺")
        String categoryName,

        @Schema(description = "级别", example = "NATIONAL")
        ProjectLevel level,

        @Schema(description = "级别中文", example = "国家级")
        String levelLabel,

        @Schema(description = "地区编码", example = "320500")
        String regionCode,

        @Schema(description = "封面")
        String cover,

        @Schema(description = "摘要")
        String summary,

        @Schema(description = "正文富文本")
        String content,

        @Schema(description = "浏览量", example = "129")
        Integer viewCount,

        @Schema(description = "发布状态", example = "PUBLISHED")
        PublishStatus publishStatus,

        @Schema(description = "起源地经度（GCJ-02）", example = "120.585300")
        BigDecimal originLng,

        @Schema(description = "起源地纬度（GCJ-02）", example = "31.298900")
        BigDecimal originLat,

        @Schema(description = "起源年代", example = "宋代")
        String originEra,

        @Schema(description = "媒体列表")
        List<MediaVO> media,

        @Schema(description = "关联传承人")
        List<InheritorBriefVO> inheritors,

        @Schema(description = "创建时间")
        Instant createdAt,

        @Schema(description = "更新时间")
        Instant updatedAt
) {

    public static ProjectDetailVO of(HeritageProject entity, String categoryName,
                                     List<MediaVO> media, List<InheritorBriefVO> inheritors) {
        return new ProjectDetailVO(entity.getId(), entity.getName(), entity.getCategoryId(), categoryName,
                entity.getLevel(), entity.getLevel().getLabel(), entity.getRegionCode(), entity.getCover(),
                entity.getSummary(), entity.getContent(), entity.getViewCount(), entity.getPublishStatus(),
                entity.getOriginLng(), entity.getOriginLat(), entity.getOriginEra(),
                media, inheritors, entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
