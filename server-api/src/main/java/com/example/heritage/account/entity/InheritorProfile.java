package com.example.heritage.account.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.enums.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 传承人档案。
 *
 * <p>{@code birthDate} 用 {@link LocalDate} 而非 Instant：生日是"日期"不是"时刻"，
 * 存成 Instant 会因时区差一天，这是常见坑。</p>
 *
 * <p>仅 {@code auditStatus = PASSED} 的档案在前台可见；驳回时必须带 {@code reviewComment}，
 * 由 Service 层校验，不靠数据库。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "inheritor_profile")
public class InheritorProfile extends BaseEntity {

    @Column(nullable = false)
    private Long accountId;

    @Column(nullable = false, length = 50)
    private String realName;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    private LocalDate birthDate;

    @Column(length = 20)
    private String regionCode;

    private Integer practiceYears;

    @Column(columnDefinition = "text")
    private String bio;

    @Column(columnDefinition = "text")
    private String honors;

    @Column(length = 50)
    private String styleSchool;

    @Column(length = 255)
    private String avatar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuditStatus auditStatus = AuditStatus.PENDING;

    private Long reviewerId;

    private Instant reviewedAt;

    @Column(length = 500)
    private String reviewComment;
}
