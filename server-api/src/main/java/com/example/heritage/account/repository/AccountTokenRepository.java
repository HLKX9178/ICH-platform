package com.example.heritage.account.repository;

import com.example.heritage.account.entity.AccountToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

/**
 * 刷新令牌仓储。
 *
 * <p>吊销全部令牌用一条 UPDATE，不查出来逐个改：登录态可能有很多条，
 * 逐条改在"改密码"这种场景下会产生 N 条 SQL。</p>
 */
public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {

    Optional<AccountToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update AccountToken t set t.revokedAt = :now where t.accountId = :accountId and t.revokedAt is null")
    int revokeAllByAccountId(@Param("accountId") Long accountId, @Param("now") Instant now);

    @Modifying
    @Query("delete from AccountToken t where t.expiresAt < :before")
    int deleteExpired(@Param("before") Instant before);
}
