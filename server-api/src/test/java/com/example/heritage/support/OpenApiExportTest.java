package com.example.heritage.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 导出 OpenAPI 规范到 {@code docs/api/openapi.yaml}。
 *
 * <p>不用 springdoc 的 maven 插件：那个插件要求构建期间有一个已启动的服务，
 * 本地和 CI 都容易因为端口、启动顺序挂掉。这里用测试跑一次真实启动，
 * 顺带验证"应用能起来 + 注解没写坏 + 实体与迁移一致"。</p>
 *
 * <p>刷新文档的命令：{@code ./mvnw test -Dtest=OpenApiExportTest}</p>
 */
@DisplayName("OpenAPI：导出规范文件")
class OpenApiExportTest extends IntegrationTestBase {

    private static final Path OUTPUT = Path.of("..", "docs", "api", "openapi.yaml");

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("导出的 yaml 含认证接口与 Bearer 安全方案")
    void shouldExportOpenApiYaml() throws IOException {
        String yaml = restTemplate.getForObject("http://localhost:" + port + "/v3/api-docs.yaml", String.class);

        assertThat(yaml).isNotNull();
        assertThat(yaml).contains("openapi:");
        assertThat(yaml).contains("/auth/login");
        assertThat(yaml).contains("bearerAuth");

        Path target = OUTPUT.toAbsolutePath().normalize();
        Files.createDirectories(target.getParent());
        Files.writeString(target, yaml);
    }
}
