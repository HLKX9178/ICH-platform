package com.example.heritage.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 模块配置。
 *
 * <p>{@code mode} 是这套配置的关键：</p>
 * <ul>
 *   <li>{@code remote}：真实调用 DeepSeek 与硅基流动，需要配密钥；</li>
 *   <li>{@code offline}：不联网，用本地哈希向量 + 抽取式回答，保证无密钥也能演示与跑测试；</li>
 *   <li>{@code auto}：有密钥走 remote，没密钥自动落 offline 并打 WARN。</li>
 * </ul>
 *
 * <p>密钥一律走环境变量，配置文件里只写占位符，见 {@code 05-日志与安全.md}。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    private String mode = "auto";

    private Llm llm = new Llm();

    private Embedding embedding = new Embedding();

    /** 检索取几条；8 条是"够用且不至于把 prompt 塞爆"的经验值 */
    private int topK = 8;

    /** 工具最多几轮，防止模型在工具之间来回打转 */
    private int maxToolRounds = 3;

    /** 会话上下文取最近几条消息 */
    private int historyLimit = 8;

    @Getter
    @Setter
    public static class Llm {

        private String baseUrl = "https://api.deepseek.com";

        private String apiKey = "";

        private String model = "deepseek-chat";

        /** 拍图识别用多模态模型；与对话模型分开配，便于换供应商 */
        private String visionModel = "deepseek-vl2";

        private double temperature = 0.3;

        private int maxTokens = 1024;

        /** 单次请求总超时（秒）；SSE 要留够时间，但也不能无限挂 */
        private int timeoutSeconds = 120;
    }

    @Getter
    @Setter
    public static class Embedding {

        private String baseUrl = "https://api.siliconflow.cn/v1";

        private String apiKey = "";

        private String model = "BAAI/bge-m3";

        /** bge-m3 输出 1024 维；改模型时这个值要跟着改，并与迁移里的 vector(N) 对齐 */
        private int dimension = 1024;

        /** 分批大小；厂商普遍限制单请求条数，16 是保守值 */
        private int batchSize = 16;
    }
}
