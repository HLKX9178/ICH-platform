package com.example.heritage.content.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.common.enums.PublishStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 资讯文章。
 *
 * <p>文章走"发布状态"而不是"审核状态"：资讯由运营自己写自己发，
 * 没有第三方提交者，套一层审核只会增加空转的待办。</p>
 *
 * <p>{@code projectId} 可空：政策和行业类资讯不挂具体项目。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "article")
public class Article extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 255)
    private String cover;

    @Column(length = 500)
    private String summary;

    @Column(columnDefinition = "text")
    private String content;

    @Column(name = "video_url", length = 255)
    private String videoUrl;

    @Column(length = 50)
    private String author;

    @Column(length = 100)
    private String source;

    @Column(name = "project_id")
    private Long projectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "publish_status", nullable = false, length = 20)
    private PublishStatus publishStatus = PublishStatus.DRAFT;

    /** 列名显式写出：{@code is_xxx} 交给隐式命名策略容易与实体字段名对不上 */
    @Column(name = "is_top", nullable = false)
    private Boolean top = Boolean.FALSE;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;

    @Column(name = "created_by")
    private Long createdBy;
}
