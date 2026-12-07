package com.example.heritage.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * 时间序列化约定。
 *
 * <p>出参统一 {@code 2026-12-07T10:00:00+08:00}：库里存 UTC（timestamptz），
 * 但前端不该自己算时区，也不该看到 {@code Z} 这种"看起来不是本地时间"的写法。</p>
 *
 * <p>入参放宽：{@code Z}、{@code +08:00}、无时区的 {@code 2026-12-07T10:00:00} 都接受，
 * 后者按东八区解释。前端很容易漏掉时区，为这个报 400 不值得。</p>
 *
 * <p>用 {@link Module} Bean 而不是自定义 {@code ObjectMapper}：
 * Boot 会把容器里的 Module 自动装配进默认 ObjectMapper，
 * 这样 {@code spring.jackson.*} 里的配置不会因为"换了一个 Mapper"而失效。</p>
 */
@Configuration
public class JacksonConfig {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter OUTPUT_FORMATTER =
            DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(ZONE);

    @Bean
    Module heritageTimeModule() {
        SimpleModule module = new SimpleModule("heritage-time");
        module.addSerializer(Instant.class, new ShanghaiInstantSerializer());
        module.addDeserializer(Instant.class, new LenientInstantDeserializer());
        return module;
    }

    static class ShanghaiInstantSerializer extends JsonSerializer<Instant> {
        @Override
        public void serialize(Instant value, JsonGenerator gen, SerializerProvider provider) throws IOException {
            // 截到秒：库里 timestamptz 有微秒精度，原样输出会变成 ...23.926293+08:00，
            // 前端展示得自己裁，也让文档里的格式说明对不上
            gen.writeString(OUTPUT_FORMATTER.format(value.truncatedTo(ChronoUnit.SECONDS)));
        }
    }

    static class LenientInstantDeserializer extends JsonDeserializer<Instant> {
        @Override
        public Instant deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            String text = parser.getText();
            if (text == null || text.isBlank()) {
                return null;
            }
            String value = text.trim();
            try {
                return OffsetDateTime.parse(value).toInstant();
            } catch (DateTimeParseException ignored) {
                // 接着尝试无时区写法
            }
            try {
                return LocalDateTime.parse(value).atZone(ZONE).toInstant();
            } catch (DateTimeParseException ignored) {
                // 最后按标准 ISO instant 解析，失败则抛出
                return Instant.parse(value);
            }
        }
    }
}
