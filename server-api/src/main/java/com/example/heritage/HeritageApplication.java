package com.example.heritage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 应用入口。
 *
 * <p>表结构由 Flyway 管理，实体只做映射校验（ddl-auto=validate），
 * 因此启动顺序是：连库 → 跑迁移 → 校验实体 → 起 Web 容器。</p>
 *
 * <p>排除 {@link UserDetailsServiceAutoConfiguration}：本项目的认证完全由自研 JWT 过滤器完成，
 * 不排除的话 Boot 会建一个带随机密码的内存用户，日志里出现一句
 * "Using generated security password"，看着像配置漏了。</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class HeritageApplication {

    public static void main(String[] args) {
        SpringApplication.run(HeritageApplication.class, args);
    }
}
