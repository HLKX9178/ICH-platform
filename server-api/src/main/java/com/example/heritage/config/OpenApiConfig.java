package com.example.heritage.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档元信息。
 *
 * <p>{@code @Tag} 的中文名就是 Apifox 导入后的分组名，因此每个 Controller 必须标，
 * 且模块名要与 {@code docs/api/接口文档-<module>.md} 对得上。</p>
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI heritageOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("非遗平台 · 后端接口")
                        .version("v0.1")
                        .description("""
                                统一约定：
                                1. 除标注"公开"的接口外，均需 `Authorization: Bearer <accessToken>`；
                                2. 响应恒为 `{code, message, data, traceId}`，`code = 0` 表示成功；
                                3. HTTP 状态码真实：400/401/403/404/409/429/5xx；
                                4. 时间格式 `2026-12-07T10:00:00+08:00`，金额为两位小数 number。
                                """)
                        .contact(new Contact().name("ICH Platform")))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("登录接口返回的 accessToken，有效期 15 分钟")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
