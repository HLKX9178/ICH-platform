package com.example.heritage.config;

import com.example.heritage.ai.provider.EmbeddingClient;
import com.example.heritage.ai.provider.LlmClient;
import com.example.heritage.ai.provider.LocalHashingEmbeddingClient;
import com.example.heritage.ai.provider.OfflineLlmClient;
import com.example.heritage.ai.provider.RemoteEmbeddingClient;
import com.example.heritage.ai.provider.RemoteLlmClient;
import com.example.heritage.ai.support.AiRuntime;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * AI 相关 Bean 的装配与模式判定。
 *
 * <p>装配放在这里而不是给实现类打 {@code @Component}：同一个接口有两套实现，
 * 用 {@code @ConditionalOnProperty} 会让"没有密钥就自动降级"这条规则分散在两个类上，
 * 而这里一处就能读完全部判定逻辑。</p>
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {

    private static final String OFFLINE_NOTE = "未配置模型密钥，当前为离线演示模式：回答由站内原文抽取生成，质量低于真实模型";

    @Bean
    EmbeddingClient embeddingClient(AiProperties properties, ObjectMapper objectMapper) {
        if (isRemote(properties)) {
            return new RemoteEmbeddingClient(properties, objectMapper);
        }
        log.warn("AI 处于离线模式：向量化使用本地字符二元组哈希，仅保证检索可用");
        return new LocalHashingEmbeddingClient(properties);
    }

    @Bean
    LlmClient llmClient(AiProperties properties, ObjectMapper objectMapper) {
        return isRemote(properties)
                ? new RemoteLlmClient(properties, objectMapper)
                : new OfflineLlmClient();
    }

    @Bean
    AiRuntime aiRuntime(AiProperties properties) {
        return isRemote(properties) ? AiRuntime.remote() : AiRuntime.offline(OFFLINE_NOTE);
    }

    /**
     * 模式判定：
     * <ul>
     *   <li>显式 {@code remote} / {@code offline} 优先；</li>
     *   <li>{@code auto} 时，两把密钥都在才算远程 —— 只有对话密钥而没向量密钥，
     *       会变成"能聊天但检索全空"，这种半残状态不如整体走离线。</li>
     * </ul>
     */
    private boolean isRemote(AiProperties properties) {
        String mode = properties.getMode() == null ? "auto" : properties.getMode().trim().toLowerCase();
        if ("remote".equals(mode)) {
            return true;
        }
        if ("offline".equals(mode)) {
            return false;
        }
        return StringUtils.hasText(properties.getLlm().getApiKey())
                && StringUtils.hasText(properties.getEmbedding().getApiKey());
    }
}
