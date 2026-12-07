package com.example.heritage.work.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.common.enums.AuditStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * 非遗作品。
 *
 * <p>作品是传承人的产出，{@code inheritorId} 不可为空；{@code projectId} 可空，
 * 因为存在"跨门类的个人创作"——强制挂项目会逼着运营先造假项目。</p>
 *
 * <p>作者修改作品后一律退回 {@code PENDING} 并清空上一轮审核痕迹，
 * 与传承人档案的处理保持一致：审完再改等于审核无效。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "work")
public class Work extends BaseEntity {

    @Column(name = "inheritor_id", nullable = false)
    private Long inheritorId;

    @Column(name = "project_id")
    private Long projectId;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 255)
    private String cover;

    @Column(length = 500)
    private String summary;

    @Column(columnDefinition = "text")
    private String description;

    /** 列名显式写出：{@code is_xxx} 的命名交给隐式策略容易与实体字段名对不上 */
    @Column(name = "is_representative", nullable = false)
    private Boolean representative = Boolean.FALSE;

    @Enumerated(EnumType.STRING)
    @Column(name = "audit_status", nullable = false, length = 20)
    private AuditStatus auditStatus = AuditStatus.PENDING;

    @Column(name = "reviewer_id")
    private Long reviewerId;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "review_comment", length = 500)
    private String reviewComment;

    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;
}
