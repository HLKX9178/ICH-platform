package com.example.heritage.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * 集成测试基类：真库 + 真迁移，不用 H2。
 *
 * <p>两套库来源，由 {@code -Dtest.db} 切换：</p>
 * <ul>
 *   <li>默认：Testcontainers 起临时 PG（CI 与干净环境用，隔离性最好）；</li>
 *   <li>{@code -Dtest.db=local}：连 Compose 里的 {@code ich_platform_test} 库。
 *       本机 Docker Desktop 的命名管道 Testcontainers 识别不了时用它，
 *       仍然是真 PG16 + pgvector，只是与开发库共用一个实例。</li>
 * </ul>
 *
 * <p>容器手动启动而非 {@code @Container} 注解：注解会无条件启动，
 * 无法在"用本地库"时跳过。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTestBase {

    private static final boolean USE_LOCAL_DB =
            "local".equalsIgnoreCase(System.getProperty("test.db", ""));

    private static final String LOCAL_URL = "jdbc:postgresql://localhost:5433/ich_platform_test";
    private static final String LOCAL_USER = "ich";
    private static final String LOCAL_PASSWORD = "ich_dev_pwd";

    private static PostgreSQLContainer<?> postgres;

    static {
        if (!USE_LOCAL_DB) {
            postgres = new PostgreSQLContainer<>("pgvector/pgvector:pg16")
                    .withDatabaseName("ich_platform_test")
                    .withUsername("ich")
                    .withPassword("ich_test_pwd");
            postgres.start();
            Runtime.getRuntime().addShutdownHook(new Thread(postgres::stop));
        }
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        if (USE_LOCAL_DB) {
            registry.add("spring.datasource.url", () -> LOCAL_URL);
            registry.add("spring.datasource.username", () -> LOCAL_USER);
            registry.add("spring.datasource.password", () -> LOCAL_PASSWORD);
            return;
        }
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
}
