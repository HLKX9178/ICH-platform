package com.example.heritage.account.service;

import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败限流：同一用户名 + IP 连续失败 5 次，锁 10 分钟。
 *
 * <p>用内存计数器而不是 Redis：单机部署够用，且不引入额外组件。
 * 代价是重启即清零、多实例不共享——这两点在答辩时如实说明即可，
 * 真要上生产再换 Redis 或 Bucket4j。</p>
 *
 * <p>键里带 IP 是必要的：只按用户名锁，攻击者可以用别人的用户名刷到锁定，
 * 变成一条"能把任意账号锁死"的拒绝服务路径。</p>
 */
@Slf4j
@Component
public class LoginAttemptGuard {

    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(10);
    /** 过期记录清理阈值，防止长期运行后 Map 无限膨胀 */
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public void checkAllowed(String username, String ip) {
        Attempt attempt = attempts.get(key(username, ip));
        if (attempt == null) {
            return;
        }
        if (attempt.lockedUntil != null && attempt.lockedUntil.isAfter(Instant.now())) {
            long minutes = Math.max(1, Duration.between(Instant.now(), attempt.lockedUntil).toMinutes() + 1);
            throw BizException.of(ErrorCode.TOO_MANY_REQUESTS,
                    "密码错误次数过多，请 " + minutes + " 分钟后再试");
        }
    }

    public void recordFailure(String username, String ip) {
        if (attempts.size() > CLEANUP_THRESHOLD) {
            evictExpired();
        }
        attempts.compute(key(username, ip), (k, old) -> {
            Attempt attempt = old == null ? new Attempt() : old;
            attempt.failures++;
            if (attempt.failures >= MAX_FAILURES) {
                attempt.lockedUntil = Instant.now().plus(LOCK_DURATION);
                log.warn("登录失败次数超限，锁定 {} 分钟", LOCK_DURATION.toMinutes());
            }
            return attempt;
        });
    }

    public void reset(String username, String ip) {
        attempts.remove(key(username, ip));
    }

    private void evictExpired() {
        Instant now = Instant.now();
        attempts.entrySet().removeIf(entry -> {
            Attempt attempt = entry.getValue();
            return attempt.lockedUntil != null && attempt.lockedUntil.isBefore(now);
        });
    }

    private String key(String username, String ip) {
        return (username == null ? "" : username) + "@" + (ip == null ? "" : ip);
    }

    private static final class Attempt {
        private int failures;
        private Instant lockedUntil;
    }
}
