package com.example.heritage.account.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * 刷新令牌记录。存 sha256 哈希，原文只出现在 HttpOnly Cookie 里。
 *
 * <p>不用 JWT 做 refresh 的原因：JWT 签发后无法吊销，
 * "禁用账号后旧凭证还能用 70 天"正是课程版踩过的坑。</p>
 *
 * <p>轮换策略：每次刷新把旧记录置 {@code revokedAt} 并把 {@code replacedBy} 指向新记录；
 * 若旧记录被再次使用，判定为凭证泄漏，吊销该账号全部令牌。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "account_token")
public class AccountToken extends BaseEntity {

    @Column(nullable = false)
    private Long accountId;

    @Column(nullable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant issuedAt;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant revokedAt;

    private Long replacedBy;

    @Column(length = 300)
    private String userAgent;

    @Column(length = 45)
    private String ip;

    public boolean isUsable() {
        return revokedAt == null && expiresAt.isAfter(Instant.now());
    }
}
