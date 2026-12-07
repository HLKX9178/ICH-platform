package com.example.heritage.content.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.common.enums.AuditStatus;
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
 * 非遗体验活动。
 *
 * <p>活动必须挂在某位传承人下：线下活动有明确的责任方，出问题要能找到人。
 * 平台自办活动也由某位传承人代为申报，不引入第四种角色。</p>
 *
 * <p>三个时间窗的先后关系（报名截止 ≤ 活动结束、结束 > 开始）在库里已用 check 约束兜底，
 * 应用层再校验一次，只是为了给出可读提示。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "activity")
public class Activity extends BaseEntity {

    @Column(name = "inheritor_id", nullable = false)
    private Long inheritorId;

    @Column(name = "project_id")
    private Long projectId;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 255)
    private String cover;

    @Column(length = 500)
    private String summary;

    @Column(columnDefinition = "text")
    private String content;

    @Column(name = "location_name", length = 150)
    private String locationName;

    @Column(length = 255)
    private String address;

    /** GCJ-02，与腾讯地图一致；用 BigDecimal 而非 double，避免"同一点"在不同端算出不同值 */
    @Column(precision = 10, scale = 6)
    private BigDecimal lng;

    @Column(precision = 10, scale = 6)
    private BigDecimal lat;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "signup_start", nullable = false)
    private Instant signupStart;

    @Column(name = "signup_end", nullable = false)
    private Instant signupEnd;

    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fee = BigDecimal.ZERO;

    @Column(length = 50)
    private String contact;

    /**
     * 已占名额。
     *
     * <p>独立字段而不是查询时 count()：报名要在一个 UPDATE 里同时校验余量与自增，
     * 否则并发下"查余量"与"加人数"之间会被插队，出现超员。</p>
     */
    @Column(name = "signup_count", nullable = false)
    private Integer signupCount = 0;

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
