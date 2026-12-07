package com.example.heritage.work.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 作品图上的讲解热点（"细节放大镜"的标注数据）。
 *
 * <p>坐标是相对封面图的百分比（0–100），不是像素：同一张图在 PC、平板、
 * 手机上是不同尺寸，存像素就得为每个断点重标一遍，换张高清图更是全废。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "work_hotspot")
public class WorkHotspot extends BaseEntity {

    @Column(name = "work_id", nullable = false)
    private Long workId;

    @Column(name = "x_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal xPercent;

    @Column(name = "y_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal yPercent;

    @Column(nullable = false, length = 50)
    private String title;

    @Column(length = 500)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
}
