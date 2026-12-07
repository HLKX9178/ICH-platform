package com.example.heritage.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * 开启 JPA 审计，让 {@code createdAt} / {@code updatedAt} 由框架填充。
 *
 * <p>不放在启动类上：测试切 slice 时可能需要关掉审计，
 * 单独成类便于用 {@code @MockBean} 或 profile 控制。</p>
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
