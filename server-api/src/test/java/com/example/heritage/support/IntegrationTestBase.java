package com.example.heritage.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * 集成测试基类：真库 + 真迁移。
 *
 * <p>不用 H2：它没有 vector 类型，JSONB 与大小写行为也和 PG 不一致，
 * 用它测出来的"通过"在真库上不成立。</p>
 *
 * <p>容器声明为 {@code static}，同一 JVM 内所有测试类共享一个实例，
 * 否则每个类起一次 PG 会让测试时间从几十秒涨到几分钟。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class IntegrationTestBase {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("pgvector/pgvector:pg16")
                    .withDatabaseName("ich_platform_test")
                    .withUsername("ich")
                    .withPassword("ich_test_pwd");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
