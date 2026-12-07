package com.example.heritage.account.entity;

import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.account.enums.AccountStatus;
import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * 统一账号：用户名、密码、角色、状态。
 *
 * <p>角色只在这一张表维护，{@code user_profile} / {@code inheritor_profile}
 * 只存各自的资料字段，避免"改角色要动三张表"。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "account")
public class Account extends BaseEntity {

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ENABLED;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    public boolean isEnabled() {
        return status == AccountStatus.ENABLED;
    }
}
