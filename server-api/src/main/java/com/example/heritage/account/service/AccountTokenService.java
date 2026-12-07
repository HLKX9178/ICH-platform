package com.example.heritage.account.service;

import com.example.heritage.account.entity.AccountToken;
import com.example.heritage.account.repository.AccountTokenRepository;
import com.example.heritage.common.web.RequestMeta;
import com.example.heritage.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * 刷新令牌的生命周期管理：签发、轮换、吊销。
 *
 * <p>令牌原文只在两处出现：生成时的返回值（写进 Cookie）和客户端手里的那份。
 * 库里始终只有 sha256 哈希——即使数据库被拖走，也无法拿它换新令牌。</p>
 *
 * <p>为什么不用 JWT 做 refresh：JWT 签发后无法吊销。
 * "禁用账号后旧凭证还能用 70 天"正是课程版踩过的坑，这里用记录表换掉它。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;

    private final AccountTokenRepository accountTokenRepository;
    private final JwtProperties jwtProperties;

    /**
     * 签发一枚新的刷新令牌，返回原文（调用方负责写进 HttpOnly Cookie）。
     */
    @Transactional
    public String issue(Long accountId, RequestMeta meta) {
        String rawToken = generateRawToken();
        accountTokenRepository.save(build(accountId, rawToken, meta));
        return rawToken;
    }

    /**
     * 轮换：作废旧记录并签发新记录，旧记录指向新记录以便审计。
     *
     * <p>必须在同一事务里完成，否则"旧的已吊销、新的没写进去"会让用户直接掉线。</p>
     */
    @Transactional
    public String rotate(AccountToken current, RequestMeta meta) {
        String rawToken = generateRawToken();
        AccountToken fresh = build(current.getAccountId(), rawToken, meta);
        accountTokenRepository.save(fresh);

        current.setRevokedAt(Instant.now());
        current.setReplacedBy(fresh.getId());
        return rawToken;
    }

    /**
     * 吊销该账号全部令牌，与调用方共用事务。
     *
     * <p>用于"改密码""禁用账号"这类需要与主操作一起提交的场景；
     * 重放检测请用 {@link #revokeAllInNewTransaction}，那里外层会抛异常回滚。</p>
     */
    @Transactional
    public int revokeAll(Long accountId) {
        return accountTokenRepository.revokeAllByAccountId(accountId, Instant.now());
    }

    /**
     * 检出重放时的处置：吊销该账号全部令牌。
     *
     * <p>用 {@code REQUIRES_NEW} 是必须的——调用方紧接着会抛异常回滚事务，
     * 如果共用事务，这次吊销会被一起回滚，等于什么都没做。</p>
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeAllInNewTransaction(Long accountId) {
        int revoked = accountTokenRepository.revokeAllByAccountId(accountId, Instant.now());
        log.warn("检测到刷新令牌重放，已吊销账号 {} 的 {} 个令牌", accountId, revoked);
    }

    /**
     * 退出登录：按原文吊销。找不到也不报错，退出必须幂等。
     */
    @Transactional
    public void revokeByRawToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        accountTokenRepository.findByTokenHash(hash(rawToken)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(Instant.now());
            }
        });
    }

    /**
     * 清理已过期的令牌，由定时任务调用。
     */
    @Transactional
    public int deleteExpired() {
        return accountTokenRepository.deleteExpired(Instant.now());
    }

    public Optional<AccountToken> findByRawToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        return accountTokenRepository.findByTokenHash(hash(rawToken));
    }

    public long refreshTtlSeconds() {
        return jwtProperties.refreshTtl().toSeconds();
    }

    private AccountToken build(Long accountId, String rawToken, RequestMeta meta) {
        Instant now = Instant.now();
        AccountToken token = new AccountToken();
        token.setAccountId(accountId);
        token.setTokenHash(hash(rawToken));
        token.setIssuedAt(now);
        token.setExpiresAt(now.plus(jwtProperties.refreshTtl()));
        token.setUserAgent(meta == null ? null : meta.userAgent());
        token.setIp(meta == null ? null : meta.ip());
        return token;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 是 JDK 强制实现的算法，走到这里说明运行环境被裁剪过
            throw new IllegalStateException("当前 JVM 不支持 SHA-256", e);
        }
    }
}
