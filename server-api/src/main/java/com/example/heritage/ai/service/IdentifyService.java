package com.example.heritage.ai.service;

import com.example.heritage.ai.entity.AiMessage;
import com.example.heritage.ai.entity.AiSession;
import com.example.heritage.ai.enums.AiRole;
import com.example.heritage.ai.provider.ChatMessage;
import com.example.heritage.ai.provider.LlmClient;
import com.example.heritage.ai.repository.AiMessageRepository;
import com.example.heritage.ai.repository.AiSessionRepository;
import com.example.heritage.ai.support.AiRateLimiter;
import com.example.heritage.ai.support.AiRuntime;
import com.example.heritage.ai.vo.IdentifyVO;
import com.example.heritage.common.enums.BusinessType;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.security.SecurityUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * 拍图识非遗：两段式。
 *
 * <p><b>为什么不用一段式</b>：让多模态模型"一边识别一边查库"时，
 * 它经常只做前者，或者把查到的内容当成识别结论。拆成两段后，
 * 第一段只负责"看图 + 出结构化 JSON"，第二段用识别出的关键词走站内检索，
 * 每一步都能单独验证、单独降级。</p>
 *
 * <p><b>图片不向量化</b>：bge-m3 是文本模型。图片只进对话上下文，
 * 检索完全依赖识别出的文字关键词。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IdentifyService {

    private static final long MAX_BYTES = 2L * 1024 * 1024;

    private static final String PROMPT = """
            你是非遗工艺识别助手。观察这张图片，判断它属于哪类非遗、具体纹样或工艺名称、寓意、可能的年代。
            只返回 JSON 对象，不要解释，不要 markdown 代码块。字段：
            {"category":"非遗类别","name":"纹样或工艺名","meaning":"寓意，30 字内","era":"可能年代","confidence":0.0,"tags":["标签"]}
            confidence 是 0 到 1 的小数。看不清或不属于非遗时，confidence 给 0，"meaning" 里说明原因。
            """;

    private final AiSessionRepository sessionRepository;
    private final AiMessageRepository messageRepository;
    private final RagService ragService;
    private final LlmClient llmClient;
    private final AiRuntime runtime;
    private final AiRateLimiter rateLimiter;
    private final ObjectMapper objectMapper;

    /**
     * 识别一张图。
     *
     * @param remoteAddr 游客限流用；登录用户按账号计
     */
    public IdentifyVO identify(MultipartFile file, String remoteAddr) {
        validate(file);

        Long accountId = SecurityUtils.currentOrEmpty().map(login -> login.accountId()).orElse(null);
        String limitKey = accountId == null ? "ip:" + remoteAddr : "account:" + accountId;
        rateLimiter.acquire(limitKey, accountId == null);

        String dataUrl = toDataUrl(file);
        AiSession session = newSession(accountId);
        AiMessage userMessage = saveMessage(session.getId(), AiRole.USER,
                "【图片识别】上传了一张图片，请识别其中的非遗元素。", imagesMeta(), null, null);

        IdentifyVO.Item item = recognize(dataUrl);
        List<IdentifyVO.Link> projects = new ArrayList<>();
        List<IdentifyVO.Link> inheritors = new ArrayList<>();
        List<IdentifyVO.Link> products = new ArrayList<>();
        List<Map<String, Object>> sources = new ArrayList<>();
        searchRelated(item, projects, inheritors, products, sources);

        String answer = summary(item);
        AiMessage saved = saveMessage(session.getId(), AiRole.ASSISTANT, answer, null, sources, null);

        boolean degraded = item.confidence() <= 0;
        log.info("拍图识别完成 session={} name={} confidence={} degraded={}",
                session.getId(), item.name(), item.confidence(), degraded);

        return new IdentifyVO(session.getId(), saved.getId(), item,
                new IdentifyVO.Related(projects, inheritors, products), degraded, runtime.mode());
    }

    // ---------------------------------------------------------------

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "请上传图片");
        }
        if (file.getSize() > MAX_BYTES) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "图片不能超过 2MB，请压缩后再上传");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "只支持图片文件");
        }
    }

    /** 第一段：只做识别，要求结构化输出；解析失败降级而不是 500 */
    private IdentifyVO.Item recognize(String dataUrl) {
        try {
            String raw = llmClient.completeJson(
                    List.of(ChatMessage.system(PROMPT), ChatMessage.user("请识别这张图片。", List.of(dataUrl))),
                    true);
            JsonNode node = parseJson(raw);
            if (node == null) {
                return degraded("识别结果格式异常，请描述物件特征后再问一次");
            }
            return new IdentifyVO.Item(
                    text(node, "category", "未知"),
                    text(node, "name", "无法识别"),
                    text(node, "meaning", ""),
                    text(node, "era", "未知"),
                    node.path("confidence").asDouble(0),
                    tags(node));
        } catch (BizException error) {
            // 50301 等外部异常：降级为可读提示，前端不至于白屏
            return degraded("识别服务暂时不可用，请稍后重试或直接描述物件特征");
        } catch (Exception error) {
            log.warn("识别结果解析失败", error);
            return degraded("识别结果格式异常，请描述物件特征后再问一次");
        }
    }

    /** 第二段：用识别出的关键词走站内检索，拿三组关联 */
    private void searchRelated(IdentifyVO.Item item, List<IdentifyVO.Link> projects,
                               List<IdentifyVO.Link> inheritors, List<IdentifyVO.Link> products,
                               List<Map<String, Object>> sources) {
        // 没识别出东西就不猜关联：拿「无法识别」去检索只会返回一堆看着像随机的条目，
        // 前端还得替我们解释"为什么识别失败却推荐了昆曲"。空列表是更诚实的答案。
        if (item.confidence() <= 0) {
            return;
        }

        String query = String.join(" ", nonBlank(item.name(), item.category(), item.meaning()));
        if (query.isBlank()) {
            return;
        }

        List<RagService.RetrievedChunk> chunks = ragService.retrieve(query, 12);
        for (RagService.RetrievedChunk chunk : chunks) {
            IdentifyVO.Link link = new IdentifyVO.Link(chunk.sourceId(), chunk.title(),
                    chunk.sourceType().name());
            switch (chunk.sourceType()) {
                case PROJECT -> addIfAbsent(projects, link, 3);
                case INHERITOR -> addIfAbsent(inheritors, link, 3);
                case PRODUCT -> addIfAbsent(products, link, 3);
                default -> {
                    // 资讯/活动/作品不作为识别结果的主推关联，避免卡片塞满
                }
            }
        }

        for (IdentifyVO.Link link : projects) {
            sources.add(Map.of("type", BusinessType.PROJECT.name(), "id", link.id(), "title", link.title()));
        }
    }

    private void addIfAbsent(List<IdentifyVO.Link> list, IdentifyVO.Link link, int max) {
        if (list.size() >= max) {
            return;
        }
        if (list.stream().anyMatch(item -> item.id().equals(link.id()))) {
            return;
        }
        list.add(link);
    }

    private String summary(IdentifyVO.Item item) {
        if (item.confidence() <= 0) {
            return "这次没能识别出明确的非遗元素。" + (item.meaning() == null ? "" : item.meaning());
        }
        return "识别为「" + item.name() + "」（" + item.category() + "），"
                + (item.meaning() == null || item.meaning().isBlank() ? "" : "寓意：" + item.meaning() + "。")
                + (item.era() == null || item.era().isBlank() ? "" : "约在" + item.era() + "。")
                + "以上为 AI 识别，仅供参考。";
    }

    private IdentifyVO.Item degraded(String reason) {
        return new IdentifyVO.Item("未知", "无法识别", reason, "未知", 0, List.of());
    }

    // ---------------------------------------------------------------
    // 解析与落库
    // ---------------------------------------------------------------

    /** 模型偶尔会在 JSON 外面包 ```json，这里剥掉围栏再解析 */
    private JsonNode parseJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String cleaned = raw.trim();
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        try {
            return objectMapper.readTree(cleaned.substring(start, end + 1));
        } catch (Exception error) {
            log.warn("识别 JSON 解析失败：{}", cleaned.length() > 200 ? cleaned.substring(0, 200) : cleaned);
            return null;
        }
    }

    private String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || value.asText().isBlank()
                ? fallback : value.asText();
    }

    private List<String> tags(JsonNode node) {
        List<String> tags = new ArrayList<>();
        JsonNode array = node.path("tags");
        if (array.isArray()) {
            array.forEach(item -> {
                if (!item.asText().isBlank() && tags.size() < 5) {
                    tags.add(item.asText());
                }
            });
        }
        return tags;
    }

    private String toDataUrl(MultipartFile file) {
        try {
            String contentType = file.getContentType() == null ? "image/jpeg" : file.getContentType();
            return "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(file.getBytes());
        } catch (Exception error) {
            throw BizException.of(ErrorCode.BAD_REQUEST, "图片读取失败，请重新上传");
        }
    }

    private AiSession newSession(Long accountId) {
        AiSession session = new AiSession();
        session.setAccountId(accountId);
        session.setTitle("拍图识非遗");
        session.setLastMessageAt(Instant.now());
        return sessionRepository.save(session);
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
        message.setTokenCount(0);
        return messageRepository.save(message);
    }

    private String imagesMeta() {
        return toJson(List.of(Map.of("count", 1, "transient", true,
                "note", "图片仅用于识别，未落库")));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception error) {
            return "[]";
        }
    }

    private List<String> nonBlank(String... values) {
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                result.add(value);
            }
        }
        return result;
    }
}
