package com.example.heritage.heritage.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.heritage.enums.ProjectLevel;
import com.example.heritage.heritage.enums.PublishStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 非遗项目主表。
 *
 * <p>经纬度用 {@link BigDecimal} 而不是 double：坐标要精确到小数点后 6 位，
 * double 的二进制误差会让"同一个点"在不同端算出不同值。</p>
 *
 * <p>坐标系统一 GCJ-02（与腾讯地图一致）。若混入 WGS-84 的坐标，
 * 地图上会偏几百米，且这种错误很难在页面上看出来。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "heritage_project")
public class HeritageProject extends BaseEntity {

    @Column(nullable = false)
    private Long categoryId;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProjectLevel level;

    @Column(length = 20)
    private String regionCode;

    @Column(length = 255)
    private String cover;

    @Column(length = 500)
    private String summary;

    @Column(columnDefinition = "text")
    private String content;

    @Column(nullable = false)
    private Integer viewCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PublishStatus publishStatus = PublishStatus.DRAFT;

    @Column(precision = 10, scale = 6)
    private BigDecimal originLng;

    @Column(precision = 10, scale = 6)
    private BigDecimal originLat;

    @Column(length = 50)
    private String originEra;

    private Long createdBy;
}
