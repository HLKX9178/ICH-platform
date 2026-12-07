package com.example.heritage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 应用入口。
 *
 * <p>表结构由 Flyway 管理，实体只做映射校验（ddl-auto=validate），
 * 因此启动顺序是：连库 → 跑迁移 → 校验实体 → 起 Web 容器。</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class HeritageApplication {

    public static void main(String[] args) {
        SpringApplication.run(HeritageApplication.class, args);
    }
}
