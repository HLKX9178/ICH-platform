package com.example.heritage.ai.provider;

import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.config.AiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 远程对话模型：DeepSeek（OpenAI 兼容）。
 *
 * <p>手写 SSE 解析而不用框架：只需要处理 {@code data: {...}} 与 {@code data: [DONE]} 两种行，
 * 引入一个流式客户端库反而多一层抽象。</p>
 *
 * <p>工具调用按 OpenAI 的增量协议拼接：每个 delta 可能只带 id、只带 name、
 * 或只带一段 arguments 片段，必须按 {@code index} 聚合 —— 这是最容易写错的地方，
 * 也是"为什么答案里工具结果对不上"的常见原因。</p>
 */
@Slf4j
@RequiredArgsConstructor
public class RemoteLlmClient implements LlmClient {

    private final AiProperties properties;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public StreamOutcome stream(List<ChatMessage> messages, List<Object> tools, Consumer<String> onDelta) {
        Map<String, Object> body = baseBody(messages);
        body.put("stream", true);
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }

        StringBuilder content = new StringBuilder();
        Map<Integer, PartialToolCall> partials = new LinkedHashMap<>();

        try {
            HttpRequest request = requestBuilder(body)
                    .header("Accept", "text/event-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<java.io.InputStream> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() != 200) {
                String error = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                log.warn("对话模型返回非 200 status={} body={}", response.statusCode(), abbreviate(error));
                throw BizException.of(ErrorCode.EXTERNAL_UNAVAILABLE, "AI 服务暂时不可用");
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String payload = line.substring(5).trim();
                    if (payload.isEmpty() || "[DONE]".equals(payload)) {
                        continue;
                    }
                    JsonNode node = objectMapper.readTree(payload);
                    JsonNode delta = node.path("choices").path(0).path("delta");
                    if (delta.hasNonNull("content")) {
                        String piece = delta.get("content").asText();
                        if (!piece.isEmpty()) {
                            content.append(piece);
                            onDelta.accept(piece);
                        }
                    }
                    JsonNode toolCalls = delta.path("tool_calls");
                    if (toolCalls.isArray()) {
                        for (JsonNode call : toolCalls) {
                            int index = call.path("index").asInt(0);
                            PartialToolCall partial = partials.computeIfAbsent(index, key -> new PartialToolCall());
                            if (call.hasNonNull("id")) {
                                partial.id = call.get("id").asText();
                            }
                            JsonNode function = call.path("function");
                            if (function.hasNonNull("name")) {
                                partial.name = function.get("name").asText();
                            }
                            if (function.hasNonNull("arguments")) {
                                partial.arguments.append(function.get("arguments").asText());
                            }
                        }
                    }
                }
            }
        } catch (BizException error) {
            throw error;
        } catch (Exception error) {
            log.warn("对话模型调用异常", error);
            throw BizException.of(ErrorCode.EXTERNAL_UNAVAILABLE, "AI 服务暂时不可用");
        }

        List<ToolCall> toolCalls = partials.values().stream()
                .filter(item -> item.name != null)
                .map(item -> new ToolCall(
                        item.id == null ? "call_" + item.name : item.id,
                        item.name,
                        item.arguments.toString()))
                .toList();

        if (content.length() == 0 && toolCalls.isEmpty()) {
            log.warn("模型返回空内容且无工具调用，可能是 prompt 或额度问题");
        }
        return new StreamOutcome(content.toString(), toolCalls);
    }

    @Override
    public String completeJson(List<ChatMessage> messages, boolean jsonMode) {
        Map<String, Object> body = baseBody(messages);
        body.put("stream", false);
        if (jsonMode) {
            // 部分兼容层不支持 response_format，靠 prompt 约束 + 解析兜底
            body.put("response_format", Map.of("type", "json_object"));
        }

        try {
            HttpRequest request = requestBuilder(body)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.warn("模型返回非 200 status={} body={}", response.statusCode(), abbreviate(response.body()));
                throw BizException.of(ErrorCode.EXTERNAL_UNAVAILABLE, "AI 服务暂时不可用");
            }

            JsonNode root = objectMapper.readTree(response.body());
            return root.path("choices").path(0).path("message").path("content").asText("");
        } catch (BizException error) {
            throw error;
        } catch (Exception error) {
            log.warn("模型调用异常", error);
            throw BizException.of(ErrorCode.EXTERNAL_UNAVAILABLE, "AI 服务暂时不可用");
        }
    }

    private Map<String, Object> baseBody(List<ChatMessage> messages) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getLlm().getModel());
        body.put("temperature", properties.getLlm().getTemperature());
        body.put("max_tokens", properties.getLlm().getMaxTokens());
        body.put("messages", messages.stream().map(this::toWireMessage).toList());
        return body;
    }

    private Map<String, Object> toWireMessage(ChatMessage message) {
        Map<String, Object> wire = new LinkedHashMap<>();
        wire.put("role", message.role());

        if (message.toolCallId() != null) {
            // tool 消息只认 tool_call_id 与 content，不能再套 content 数组
            wire.put("tool_call_id", message.toolCallId());
            wire.put("content", message.content());
            return wire;
        }

        if (message.images() != null && !message.images().isEmpty()) {
            List<Map<String, Object>> parts = new ArrayList<>();
            parts.add(Map.of("type", "text", "text", message.content()));
            for (String image : message.images()) {
                parts.add(Map.of("type", "image_url", "image_url", Map.of("url", image)));
            }
            wire.put("content", parts);
        } else {
            wire.put("content", message.content());
        }

        if (message.toolCalls() != null && !message.toolCalls().isEmpty()) {
            List<Map<String, Object>> calls = new ArrayList<>();
            for (ToolCall call : message.toolCalls()) {
                Map<String, Object> function = new LinkedHashMap<>();
                function.put("name", call.name());
                function.put("arguments", call.arguments());
                calls.add(Map.of("id", call.id(), "type", "function", "function", function));
            }
            wire.put("tool_calls", calls);
        }
        return wire;
    }

    private HttpRequest.Builder requestBuilder(Map<String, Object> body) {
        return HttpRequest.newBuilder()
                .uri(URI.create(endpoint()))
                .timeout(Duration.ofSeconds(properties.getLlm().getTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + properties.getLlm().getApiKey());
    }

    private String endpoint() {
        String base = properties.getLlm().getBaseUrl();
        base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        return base.endsWith("/v1") ? base + "/chat/completions" : base + "/v1/chat/completions";
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= 200 ? text : text.substring(0, 200);
    }

    /** 工具调用的增量拼装容器 */
    private static final class PartialToolCall {
        private String id;
        private String name;
        private final StringBuilder arguments = new StringBuilder();
    }
}
