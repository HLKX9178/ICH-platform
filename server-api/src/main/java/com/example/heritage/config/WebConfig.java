package com.example.heritage.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 上传文件的静态访问映射：{@code /files/**} → 本地存储目录。
 *
 * <p>存相对路径、前端拼域名，后端不返回绝对地址：换域名或加 CDN 时不用改数据。</p>
 *
 * <p>安全边界：这里只负责"能访问"，"能上传什么"由上传接口的白名单把关。
 * html/svg 这类可执行内容一律不进入白名单，否则等于给自己开了一个 XSS 入口。</p>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String storagePath;
    private final String publicPrefix;

    public WebConfig(@Value("${app.file.storage-path}") String storagePath,
                     @Value("${app.file.public-prefix}") String publicPrefix) {
        this.storagePath = storagePath;
        this.publicPrefix = publicPrefix;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(storagePath).toAbsolutePath().normalize();
        registry.addResourceHandler(publicPrefix + "/**")
                .addResourceLocations(root.toUri().toString())
                .setCachePeriod(3600);
    }
}
