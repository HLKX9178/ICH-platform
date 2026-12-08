package com.example.heritage.ai.service;

import com.example.heritage.ai.dto.ChatDTO;
import com.example.heritage.ai.entity.AiMessage;
import com.example.heritage.ai.entity.AiSession;
import com.example.heritage.ai.enums.AiRole;
import com.example.heritage.ai.provider.ChatMessage;
import com.example.heritage.ai.provider.LlmClient;
import com.example.heritage.ai.provider.ToolCall;
import com.example.heritage.ai.repository.AiMessageRepository;
import com.example.heritage.ai.repository.AiSessionRepository;
import com.example.heritage.ai.support.AiRuntime;
import com.example.heritage.ai.tool.ToolRegistry;
import com.example.heritage.common.enums.BusinessType;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.config.AiProperties;
import com.example.heritage.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI 对话：检索 → 拼上下文 → 流式回答 → 落库。
 *
 * <p>三个设计点：</p>
 * <ol>
 *   <li><b>SSE 在独立线程跑</b>：HTTP 线程只负责返回 emitter，否则一次 30 秒的生成会占着容器线程；</li>
 *   <li><b>先落库再 complete</b>：客户端断连时 {@code send} 会抛异常，
 *       但消息已经写进库，历史会话里能看到"问到一半跑了"的那条；</li>
 *   <li><b>断连不重试</b>：重试会重复计费且用户已经走了，把已生成的部分留住更有价值。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private static final String RULES = """
            你是「非遗数字馆」的讲解助手。只依据下面【站内资料】回答。
            要求：
            1. 资料没有覆盖的内容，直接说"站内资料暂未收录"，不要凭常识编造；
            2. 用中文，分点作答，每点不超过两句话；
            3. 引用资料时在句末标编号，如 [1][2]，编号对应资料序号；
            4. 不要提"资料片段""向量检索""上下文"这类实现细节。
            """;

    private final AiSessionRepository sessionRepository;
    private final AiMessageRepository messageRepository;
    private final RagService ragService;
    private final LlmClient llmClient;
    private final ToolRegistry toolRegistry;
    private final AiProperties properties;
    private final AiRuntime runtime;
    private final ObjectMapper objectMapper;

    /**
     * 单机线程池：4 条并发足够课程演示。
     *
     * <p>不共用 Spring 的 task executor：AI 请求是长任务（最长 120 秒），
     * 混进公共池会把定时任务和异步事件一起拖住。</p>
     */
    private final ExecutorService executor = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "ai-chat");
        thread.setDaemon(true);
        return thread;
    });

    public SseEmitter chat(ChatDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        SseEmitter emitter = new SseEmitter(120_000L);
        executor.submit(() -> execute(emitter, accountId, dto));
        return emitter;
    }

    private void execute(SseEmitter emitter, Long accountId, ChatDTO dto) {
        StringBuilder answer = new StringBuilder();
        List<Map<String, Object>> toolTrace = new ArrayList<>();
        AiSession session = null;

        try {
            session = resolveSession(accountId, dto);
            // 仓储按 id 倒序取最近 8 条，这里翻回时间正序再拼上下文
            List<AiMessage> history = new ArrayList<>(messageRepository
                    .findTop8BySessionIdOrderByIdDesc(session.getId()));
            java.util.Collections.reverse(history);

            AiMessage userMessage = saveMessage(session.getId(), AiRole.USER, dto.question(),
                    imagesMeta(dto.images()), null, null);
            touchSession(session, dto.question());

            send(emitter, "meta", mapOf(
                    "sessionId", session.getId(),
                    "messageId", userMessage.getId(),
                    "mode", runtime.mode(),
                    "offline", runtime.offline(),
                    "note", runtime.note()));

            List<RagService.RetrievedChunk> chunks = ragService.retrieve(dto.question(), properties.getTopK());
            List<Map<String, Object>> sources = toSources(chunks);
            List<ChatMessage> messages = buildMessages(history, dto, chunks);

            if (runtime.offline()) {
                answer.append(extractiveAnswer(chunks));
                streamText(emitter, answer.toString());
            } else {
                answer.append(streamWithTools(emitter, messages, toolTrace));
            }

            send(emitter, "sources", sources);

            AiMessage saved = saveMessage(session.getId(), AiRole.ASSISTANT, answer.toString(),
                    null, sources, toolTrace);

            send(emitter, "done", mapOf(
                    "sessionId", session.getId(),
                    "messageId", saved.getId(),
                    "tokens", estimateTokens(answer),
                    "mode", runtime.mode()));

            emitter.complete();
            log.info("AI 回答完成 session={} chars={} sources={} tools={}",
                    session.getId(), answer.length(), sources.size(), toolTrace.size());
        } catch (BizException error) {
            log.warn("AI 对话业务异常 code={} message={}", error.getErrorCode().getCode(), error.getMessage());
            persistPartial(session, answer, toolTrace);
            send(emitter, "error", mapOf("code", error.getErrorCode().getCode(), "message", error.getMessage()));
            emitter.complete();
        } catch (Exception error) {
            log.error("AI 对话异常", error);
            persistPartial(session, answer, toolTrace);
            send(emitter, "error", mapOf("code", ErrorCode.INTERNAL_ERROR.getCode(),
                    "message", ErrorCode.INTERNAL_ERROR.getMessage()));
            emitter.complete();
        }
    }

    // ---------------------------------------------------------------
    // 工具循环
    // ---------------------------------------------------------------

    /**
     * 流式 + 工具调用。
     *
     * <p>为什么先带工具流式、失败再收口：绝大多数非遗问题靠检索就够了，
     * 不必为"可能要调工具"先做一次非流式决策调用 —— 那会让常见路径的延迟翻倍。</p>
     *
     * <p>轮数上限来自配置（默认 3）：模型偶尔会在两个工具之间来回打转，
     * 最后一轮去掉工具，强制它给结论。</p>
     */
    private String streamWithTools(SseEmitter emitter, List<ChatMessage> messages,
                                   List<Map<String, Object>> toolTrace) {
        List<ChatMessage> conversation = new ArrayList<>(messages);
        int maxRounds = Math.max(1, properties.getMaxToolRounds());

        for (int round = 1; round <= maxRounds; round++) {
            boolean allowTools = round < maxRounds;
            List<Object> tools = allowTools ? toolRegistry.specs() : List.of();

            StringBuilder roundContent = new StringBuilder();
            LlmClient.StreamOutcome outcome = llmClient.stream(conversation, tools, piece -> {
                roundContent.append(piece);
                sendQuietly(emitter, "delta", mapOf("text", piece));
            });

            if (outcome.toolCalls().isEmpty()) {
                return outcome.content() == null ? roundContent.toString() : outcome.content();
            }

            conversation.add(ChatMessage.assistantWithTools(outcome.content(), outcome.toolCalls()));
            for (ToolCall call : outcome.toolCalls()) {
                sendQuietly(emitter, "tool", mapOf("name", call.name(), "status", "running"));
                String result = toolRegistry.execute(call.name(), call.arguments());
                toolTrace.add(mapOf("name", call.name(), "arguments", call.arguments()));
                conversation.add(ChatMessage.tool(call.id(), result));
                sendQuietly(emitter, "tool", mapOf("name", call.name(), "status", "done"));
            }
        }
        return "抱歉，这个问题需要查询的内容较多，暂时没能给出结论。可以换个更具体的问法，比如指定项目或地区。";
    }

    // ---------------------------------------------------------------
    // 上下文与降级作答
    // ---------------------------------------------------------------

    private List<ChatMessage> buildMessages(List<AiMessage> history, ChatDTO dto,
                                            List<RagService.RetrievedChunk> chunks) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(RULES + "\n\n" + contextBlock(chunks)));

        for (AiMessage message : history) {
            if (message.getContent() == null || message.getContent().isBlank()) {
                continue;
            }
            messages.add(message.getRole() == AiRole.USER
                    ? ChatMessage.user(message.getContent())
                    : ChatMessage.assistant(message.getContent()));
        }

        messages.add(dto.images() == null || dto.images().isEmpty()
                ? ChatMessage.user(dto.question())
                : ChatMessage.user(dto.question(), dto.images()));
        return messages;
    }

    private String contextBlock(List<RagService.RetrievedChunk> chunks) {
        if (chunks.isEmpty()) {
            return "【站内资料】未检索到相关内容。请如实告知用户站内暂未收录，并建议换个问法。";
        }
        StringBuilder builder = new StringBuilder("【站内资料】\n");
        for (int i = 0; i < chunks.size(); i++) {
            RagService.RetrievedChunk chunk = chunks.get(i);
            builder.append('[').append(i + 1).append("] 《")
                    .append(chunk.title() == null ? "未命名" : chunk.title())
                    .append("》（").append(labelOf(chunk.sourceType())).append("）\n")
                    .append(chunk.content()).append("\n\n");
        }
        return builder.toString();
    }

    /**
     * 离线模式的抽取式回答。
     *
     * <p>不做归纳、不改写，只把命中的原文前两句摘出来并标号 ——
     * 这样"答得笨"是明摆着的，用户不会误以为模型在编。meta 事件里也标了 offline。</p>
     */
    private String extractiveAnswer(List<RagService.RetrievedChunk> chunks) {
        if (chunks.isEmpty()) {
            return "站内资料暂未收录与这个问题相关的内容。可以试试问某个具体项目（如苏绣、昆曲）的工艺、历史或传承人。";
        }
        StringBuilder builder = new StringBuilder("根据站内资料，可以这样理解：\n\n");
        int index = 0;
        for (RagService.RetrievedChunk chunk : chunks) {
            if (index >= 3) {
                break;
            }
            index++;
            String snippet = firstSentences(chunk.content(), 110);
            builder.append('[').append(index).append("] ")
                    .append(chunk.title() == null ? "站内内容" : chunk.title())
                    .append("：").append(snippet).append("\n\n");
        }
        builder.append("以上内容由站内资料原文摘取，未做改写（当前为离线演示模式）。");
        return builder.toString();
    }

    private String firstSentences(String text, int maxChars) {
        String plain = text.replaceAll("<[^>]+>", "").replaceAll("\\s+", " ").trim();
        // 去掉切块时加的书名号前缀，避免回答里出现两次标题
        plain = plain.replaceAll("^《[^》]*》", "").trim();
        int cut = plain.length();
        for (int i = 0; i < Math.min(plain.length(), maxChars); i++) {
            char ch = plain.charAt(i);
            if (ch == '。' || ch == '！' || ch == '？') {
                cut = i + 1;
                break;
            }
        }
        cut = Math.min(cut, maxChars);
        return plain.length() <= cut ? plain : plain.substring(0, cut) + "…";
    }

    // ---------------------------------------------------------------
    // 落库
    // ---------------------------------------------------------------

    private AiSession resolveSession(Long accountId, ChatDTO dto) {
        if (dto.sessionId() != null) {
            return sessionRepository.findByIdAndAccountId(dto.sessionId(), accountId)
                    .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "会话不存在"));
        }
        AiSession session = new AiSession();
        session.setAccountId(accountId);
        session.setTitle(truncate(dto.question(), 30));
        session.setLastMessageAt(Instant.now());
        return sessionRepository.save(session);
    }

    private void touchSession(AiSession session, String question) {
        session.setLastMessageAt(Instant.now());
        if (session.getTitle() == null || session.getTitle().isBlank()) {
            session.setTitle(truncate(question, 30));
        }
        sessionRepository.save(session);
    }

    private AiMessage saveMessage(Long sessionId, AiRole role, String content, String images,
                                  List<Map<String, Object>> sources, List<Map<String, Object>> toolTrace) {
        AiMessage message = new AiMessage();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        message.setImages(images);
        message.setSources(sources == null || sources.isEmpty() ? null : toJson(sources));
        message.setToolTrace(toolTrace == null || toolTrace.isEmpty() ? null : toJson(toolTrace));
        message.setTokenCount(estimateTokens(content == null ? new StringBuilder() : new StringBuilder(content)));
        return messageRepository.save(message);
    }

    /** 出异常时把已生成的部分留下来，避免"问了一半"的消息凭空消失 */
    private void persistPartial(AiSession session, StringBuilder answer, List<Map<String, Object>> toolTrace) {
        if (session == null || answer.isEmpty()) {
            return;
        }
        try {
            saveMessage(session.getId(), AiRole.ASSISTANT, answer.toString(), null, null, toolTrace);
        } catch (Exception error) {
            log.warn("保存部分回答失败", error);
        }
    }

    // ---------------------------------------------------------------
    // SSE 与工具方法
    // ---------------------------------------------------------------

    private void send(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data, MediaType.APPLICATION_JSON));
        } catch (Exception error) {
            // 客户端已断开：不打断落库流程，让消息照常保存
            log.debug("SSE 发送失败（客户端可能已断开）event={}", event);
        }
    }

    private void sendQuietly(SseEmitter emitter, String event, Object data) {
        send(emitter, event, data);
    }

    private void streamText(SseEmitter emitter, String text) {
        int step = 24;
        for (int i = 0; i < text.length(); i += step) {
            sendQuietly(emitter, "delta", mapOf("text", text.substring(i, Math.min(i + step, text.length()))));
        }
    }

    private List<Map<String, Object>> toSources(List<RagService.RetrievedChunk> chunks) {
        List<Map<String, Object>> sources = new ArrayList<>();
        Map<String, Boolean> seen = new LinkedHashMap<>();
        for (RagService.RetrievedChunk chunk : chunks) {
            String key = chunk.sourceType() + ":" + chunk.sourceId();
            if (seen.containsKey(key)) {
                continue;
            }
            seen.put(key, Boolean.TRUE);
            Map<String, Object> source = new LinkedHashMap<>();
            source.put("type", chunk.sourceType().name());
            source.put("typeLabel", labelOf(chunk.sourceType()));
            source.put("id", chunk.sourceId());
            source.put("title", chunk.title());
            source.put("chunkId", chunk.chunkId());
            source.put("score", Math.round(chunk.score() * 1000) / 1000.0);
            sources.add(source);
            if (sources.size() >= 5) {
                break;
            }
        }
        return sources;
    }

    private String imagesMeta(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        // 不存 base64：一条消息几 MB 会让库和备份都变重，历史回看只需知道"带过图"
        return toJson(List.of(mapOf("count", images.size(), "transient", true,
                "note", "图片仅在本次请求中使用，未落库")));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception error) {
            log.warn("JSON 序列化失败", error);
            return "[]";
        }
    }

    private Map<String, Object> mapOf(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }

    private String labelOf(BusinessType type) {
        return type.label();
    }

    private int estimateTokens(CharSequence text) {
        // 中文约 2 字 1 token，英文约 4 字符 1 token，取 1.6 作为粗估
        return text == null ? 0 : (int) Math.ceil(text.length() / 1.6);
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }
}
