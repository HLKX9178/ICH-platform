package com.example.heritage.product.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.product.enums.ProductCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 文创商品。
 *
 * <p>前台可见需要两个条件同时成立：{@code auditStatus = PASSED} 且 {@code onShelf = true}。
 * 分开两个字段而不是合成一个状态机，是因为它们由不同角色控制——审核是管理员的动作，
 * 上架是传承人的动作，合成一个枚举会让"审核通过后谁来上架"变得含糊。</p>
 *
 * <p>价格用 {@link BigDecimal}：金额用 double 会在累加时出现 0.1+0.2=0.30000000000000004，
 * 这不是格式问题，是账目问题。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "product")
public class Product extends BaseEntity {

    @Column(name = "inheritor_id", nullable = false)
    private Long inheritorId;

    @Column(name = "project_id")
    private Long projectId;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ProductCategory category;

    @Column(length = 255)
    private String cover;

    @Column(length = 500)
    private String summary;

    @Column(columnDefinition = "text")
    private String description;

    @Column(length = 1000)
    private String craft;

    @Column(length = 1000)
    private String meaning;

    @Column(length = 1000)
    private String notice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer stock = 0;

    /** 累计销量只统计已支付订单；取消订单会回退，见 OrderService */
    @Column(nullable = false)
    private Integer sales = 0;

    @Column(name = "on_shelf", nullable = false)
    private Boolean onShelf = Boolean.FALSE;

    @Enumerated(EnumType.STRING)
    @Column(name = "audit_status", nullable = false, length = 20)
    private AuditStatus auditStatus = AuditStatus.PENDING;

    @Column(name = "reviewer_id")
    private Long reviewerId;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "review_comment", length = 500)
    private String reviewComment;
}
