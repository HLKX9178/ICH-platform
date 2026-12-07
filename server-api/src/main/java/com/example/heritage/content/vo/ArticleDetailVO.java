package com.example.heritage.content.vo;

import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.content.entity.Article;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 资讯详情。
 */
@Schema(description = "资讯详情")
public record ArticleDetailVO(

        @Schema(description = "资讯 ID", example = "1")
        Long id,

        @Schema(description = "标题")
        String title,

        @Schema(description = "封面图")
        String cover,

        @Schema(description = "摘要")
        String summary,

        @Schema(description = "富文本正文")
        String content,

        @Schema(description = "视频地址")
        String videoUrl,

        @Schema(description = "作者")
        String author,

        @Schema(description = "来源")
        String source,

        @Schema(description = "关联项目 ID")
        Long projectId,

        @Schema(description = "关联项目名称")
        String projectName,

        @Schema(description = "发布状态", example = "PUBLISHED")
        PublishStatus publishStatus,

        @Schema(description = "是否置顶", example = "true")
        Boolean top,

        @Schema(description = "排序值", example = "0")
        Integer sortOrder,

        @Schema(description = "浏览量", example = "36")
        Integer viewCount,

        @Schema(description = "发布时间", example = "2026-12-07T10:00:00+08:00")
        Instant createdAt,

        @Schema(description = "最后修改时间", example = "2026-12-07T10:00:00+08:00")
        Instant updatedAt
) {

    public static ArticleDetailVO of(Article article, String projectName) {
        return new ArticleDetailVO(article.getId(), article.getTitle(), article.getCover(), article.getSummary(),
                article.getContent(), article.getVideoUrl(), article.getAuthor(), article.getSource(),
                article.getProjectId(), projectName, article.getPublishStatus(), article.getTop(),
                article.getSortOrder(), article.getViewCount(), article.getCreatedAt(), article.getUpdatedAt());
    }
}
