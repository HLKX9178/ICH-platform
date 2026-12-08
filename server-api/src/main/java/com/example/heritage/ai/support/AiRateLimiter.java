package com.example.heritage.ai.support;

import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 单机内存限流。
 *
 * <p>为什么不引 Redis：课程部署是单实例，多实例才需要共享计数；
 * 为 10 次/天的额度上 Redis 属于过度设计，也会多一个答辩现场可能起不来的依赖。</p>
 *
 * <p>代价写清楚：重启即清零、不跨实例。真要防刷，应该在网关层做，
 * 这里的定位是"防止一个脚本把额度和费用刷爆"。</p>
 */
@Component
public class AiRateLimiter {

    /** 登录用户：每天 10 次识别 */
    private static final int ACCOUNT_DAILY = 10;

    /** 游客：每天 3 次（按 IP） */
    private static final int ANONYMOUS_DAILY = 3;

    private final Map<String, AtomicInteger> counters = new ConcurrentHashMap<>();
    private volatile LocalDate currentDay = LocalDate.now(ZoneId.of("Asia/Shanghai"));

    /**
     * 取一次额度。
     *
     * @param key 已登录用 {@code account:<id>}，游客用 {@code ip:<addr>}
     */
    public void acquire(String key, boolean anonymous) {
        rolloverIfNeeded();
        int limit = anonymous ? ANONYMOUS_DAILY : ACCOUNT_DAILY;
        AtomicInteger counter = counters.computeIfAbsent(key, item -> new AtomicInteger());
        int used = counter.incrementAndGet();
        if (used > limit) {
            throw BizException.of(ErrorCode.TOO_MANY_REQUESTS,
                    "今天的识别次数已用完（每日 " + limit + " 次），请明天再试");
        }
    }

    /** 跨天时清空计数：不清理 map 的话，长期运行会积累无用的键 */
    private void rolloverIfNeeded() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        if (!today.equals(currentDay)) {
            synchronized (this) {
                if (!today.equals(currentDay)) {
                    counters.clear();
                    currentDay = today;
                }
            }
        }
    }

    /** 仅供测试与排障：当前时刻 */
    Instant now() {
        return Instant.now();
    }
}
