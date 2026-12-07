package com.example.heritage.heritage.vo;

import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.enums.ProjectLevel;
import com.example.heritage.heritage.enums.PublishStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 项目列表项。
 *
 * <p>带 {@code levelLabel} 与 {@code categoryName}：列表页要显示"省级 · 传统技艺"，
 * 如果只给枚举码，每个前端页面都要自己维护一份中文映射。</p>
 */
@Schema(description = "非遗项目列表项")
public record ProjectListVO(

        @Schema(description = "ID", example = "1")
        Long id,

        @Schema(description = "名称", example = "苏绣")
        String name,

        @Schema(description = "封面")
        String cover,

        @Schema(description = "摘要")
        String summary,

        @Schema(description = "级别", example = "NATIONAL")
        ProjectLevel level,

        @Schema(description = "级别中文", example = "国家级")
        String levelLabel,

        @Schema(description = "门类 ID", example = "1")
        Long categoryId,

        @Schema(description = "门类名称", example = "传统技艺")
        String categoryName,

        @Schema(description = "地区编码", example = "320500")
        String regionCode,

        @Schema(description = "浏览量", example = "128")
        Integer viewCount,

        @Schema(description = "发布状态", example = "PUBLISHED")
        PublishStatus publishStatus,

        @Schema(description = "创建时间", example = "2026-12-07T17:10:00+08:00")
        Instant createdAt
) {

    public static ProjectListVO of(HeritageProject entity, String categoryName) {
        return new ProjectListVO(entity.getId(), entity.getName(), entity.getCover(), entity.getSummary(),
                entity.getLevel(), entity.getLevel().getLabel(), entity.getCategoryId(), categoryName,
                entity.getRegionCode(), entity.getViewCount(), entity.getPublishStatus(), entity.getCreatedAt());
    }
}
