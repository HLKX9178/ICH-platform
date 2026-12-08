package com.example.heritage.ai.provider;

import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.config.AiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 远程向量化：硅基流动 bge-m3（OpenAI 兼容接口）。
 *
 * <p>失败一律抛 {@code 50301}，不吞异常：检索是回答质量的前提，
 * 静默降级成"无引用回答"会让用户以为模型在胡说，比直接报错更糟。</p>
 */
@Slf4j
@RequiredArgsConstructor
public class RemoteEmbeddingClient implements EmbeddingClient {

    private final AiProperties properties;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public List<float[]> embed(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }

        int dimension = properties.getEmbedding().getDimension();
        List<float[]> vectors = new ArrayList<>(texts.size());
        int batchSize = Math.max(1, properties.getEmbedding().getBatchSize());

        // 分批：厂商普遍限制单请求条数，且大批量失败会拖垮整个入库任务
        for (int start = 0; start < texts.size(); start += batchSize) {
            List<String> batch = texts.subList(start, Math.min(start + batchSize, texts.size()));
            vectors.addAll(embedBatch(batch, dimension));
        }
        return vectors;
    }

    @Override
    public int dimension() {
        return properties.getEmbedding().getDimension();
    }

    private List<float[]> embedBatch(List<String> batch, int dimension) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getEmbedding().getModel());
        body.put("input", batch);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint()))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + properties.getEmbedding().getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("向量化失败 status={} body={}", response.statusCode(), abbreviate(response.body()));
                throw BizException.of(ErrorCode.EXTERNAL_UNAVAILABLE, "向量化服务暂时不可用");
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode data = root.path("data");
            List<float[]> vectors = new ArrayList<>(batch.size());
            for (JsonNode item : data) {
                JsonNode embedding = item.path("embedding");
                if (embedding.size() != dimension) {
                    // 维度不一致会让 cast 到 vector(1024) 直接失败，提前给出可读的错误
                    throw BizException.of(ErrorCode.EXTERNAL_UNAVAILABLE,
                            "向量维度与配置不一致：期望 " + dimension + "，实际 " + embedding.size());
                }
                float[] vector = new float[dimension];
                for (int i = 0; i < dimension; i++) {
                    vector[i] = (float) embedding.get(i).asDouble();
                }
                vectors.add(vector);
            }
            return vectors;
        } catch (BizException error) {
            throw error;
        } catch (Exception error) {
            log.warn("向量化调用异常", error);
            throw BizException.of(ErrorCode.EXTERNAL_UNAVAILABLE, "向量化服务暂时不可用");
        }
    }

    private String endpoint() {
        String base = properties.getEmbedding().getBaseUrl();
        base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        return base.endsWith("/v1") ? base + "/embeddings" : base + "/v1/embeddings";
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= 200 ? text : text.substring(0, 200);
    }
}
