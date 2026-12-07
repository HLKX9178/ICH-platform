package com.example.heritage.content.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.content.enums.SignupStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * 活动报名。
 *
 * <p>{@code (activityId, accountId)} 唯一：一人一活动只有一条记录。
 * 取消后再报名是把这条记录改回 {@code SIGNED_UP} 并重新占名额，
 * 不是插新行——否则名单里同一个人的历史报名会越积越多。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "activity_signup")
public class ActivitySignup extends BaseEntity {

    @Column(name = "activity_id", nullable = false)
    private Long activityId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "signup_no", nullable = false, length = 32)
    private String signupNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SignupStatus status = SignupStatus.SIGNED_UP;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(length = 200)
    private String remark;
}
