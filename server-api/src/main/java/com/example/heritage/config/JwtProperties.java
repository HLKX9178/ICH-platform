package com.example.heritage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * JWT 配置。
 *
 * @param secret     签名密钥，**至少 32 字节**，生产环境必须由 {@code JWT_SECRET} 注入
 * @param accessTtl  访问令牌有效期，短到"禁用账号后的窗口可以接受"
 * @param refreshTtl 刷新令牌有效期，长到"一周不用重登"
 * @param issuer     签发方，解析时校验，防止别处的同密钥 token 混进来
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration accessTtl, Duration refreshTtl, String issuer) {
}
