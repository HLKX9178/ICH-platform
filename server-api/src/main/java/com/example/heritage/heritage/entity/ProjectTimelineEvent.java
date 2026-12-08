package com.example.heritage.heritage.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 项目时间轴节点（时空卡）。
 *
 * <p>只存展示需要的最小集合：年代分组 + 年份文案 + 文案 + 坐标 + 配图。
 * 不存"真实日期"：非遗考据大多是"约某年""某朝代"，强行存 date 会逼着录入者编一个精确值。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "project_timeline_event")
public class ProjectTimelineEvent extends BaseEntity {

    @Column(nullable = false)
    private Long projectId;

    /** 年代分组，前端用它做时间轴刻度，如 宋 / 明 / 近代 / 当代 */
    @Column(nullable = false, length = 50)
    private String era;

    /** 展示用年份文案，如「约 1086 年」 */
    @Column(length = 30)
    private String yearLabel;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    /** 该节点坐标，GCJ-02；为空表示沿用项目起源地坐标 */
    @Column(precision = 10, scale = 6)
    private BigDecimal lng;

    @Column(precision = 10, scale = 6)
    private BigDecimal lat;

    @Column(length = 255)
    private String imageUrl;

    @Column(nullable = false)
    private Integer sortOrder = 0;
}
