package com.example.heritage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 订单相关配置。
 *
 * <p>{@code timeoutMinutes} 决定支付截止时间，{@code sweepIntervalMs} 是扫描间隔。
 * 两者都放进配置而不是写死常量，答辩时可以把超时临时改成 1 分钟演示自动取消，
 * 不必改代码重新打包。</p>
 */
@ConfigurationProperties(prefix = "app.order")
public record OrderProperties(int timeoutMinutes, long sweepIntervalMs) {

    public OrderProperties {
        if (timeoutMinutes <= 0) {
            timeoutMinutes = 30;
        }
        if (sweepIntervalMs <= 0) {
            sweepIntervalMs = 60_000L;
        }
    }
}
