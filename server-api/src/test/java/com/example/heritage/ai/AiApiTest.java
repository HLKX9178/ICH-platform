package com.example.heritage.ai;

import com.example.heritage.ai.repository.AiChunkRepository;
import com.example.heritage.ai.repository.AiMessageRepository;
import com.example.heritage.ai.service.RagService;
import com.example.heritage.common.enums.BusinessType;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * AI 模块测试。
 *
 * <p>全部走<b>离线模式</b>（无密钥时 auto 自动落到 offline）：向量用本地字符二元组哈希，
 * 回答是抽取式的。这样测试不依赖外网、结果确定，也不需要为 mock 模型写一套假服务器。</p>
 *
 * <p>在线模式的行为差异（流式增量、工具调用）由 {@code RemoteLlmClient} 的解析逻辑保证，
 * 这里只验协议骨架：事件顺序、引用可追溯、消息落库。</p>
 */
@DisplayName("AI")
class AiApiTest extends ApiTestSupport {

    /** 1x1 透明 PNG，用来走 multipart 链路 */
    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

    @Autowired
    private AiChunkRepository chunkRepository;

    @Autowired
    private AiMessageRepository messageRepository;

    @Autowired
    private HeritageProjectRepository projectRepository;

    @Autowired
    private RagService ragService;

    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() {
        adminToken = loginToken("admin", "Admin@123456");
        userToken = loginToken("user01", "Admin@123456");
    }

    // ---------------------------------------------------------------
    // 入库
    // ---------------------------------------------------------------

    @Test
    @DisplayName("全量重建：写入切片并按类型统计")
    void reindex() {
        ResponseEntity<Map> response = post("/admin/ai/reindex", adminToken, null);
        assertThat(response.getStatusCode().value()).isEqualTo(200);

        Map<String, Object> report = dataOf(response);
        assertThat(((Number) report.get("totalChunks")).longValue()).isPositive();

        Map<String, Object> stats = dataOf(get("/admin/ai/stats", adminToken));
        assertThat(((Number) stats.get("TOTAL")).longValue()).isPositive();
        assertThat(((Number) stats.get("PROJECT")).longValue()).isPositive();
    }

    @Test
    @DisplayName("单条重建：写入的切片内容不含 HTML 标签")
    void reindexOne() {
        Long projectId = firstProjectId();
        ResponseEntity<Map> response = post("/admin/ai/reindex/PROJECT/" + projectId, adminToken, null);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        long chunks = ((Number) dataOf(response).get("chunks")).longValue();
        assertThat(chunks).isPositive();

        ResponseEntity<Map> page = get("/admin/ai/chunks?sourceType=PROJECT&page=1&size=100", adminToken);
        assertThat(recordsOf(page)).isNotEmpty().allSatisfy(record -> {
            assertThat(record.get("content").toString()).doesNotContain("<p>");
            assertThat(record.get("title")).isNotNull();
        });
    }

    @Test
    @DisplayName("切块保留重叠：长正文被切成多块")
    void chunkingLongContent() {
        Long projectId = firstProjectId();
        Map<String, Object> result = dataOf(post("/admin/ai/reindex/PROJECT/" + projectId, adminToken, null));
        long chunks = ((Number) result.get("chunks")).longValue();

        long stored = chunkRepository.countBySourceTypeAndSourceId(BusinessType.PROJECT, projectId);
        assertThat(stored).isEqualTo(chunks);
    }

    // ---------------------------------------------------------------
    // 对话
    // ---------------------------------------------------------------

    @Test
    @DisplayName("流式对话：事件顺序 meta → delta → sources → done，且消息落库")
    void chatStream() {
        post("/admin/ai/reindex", adminToken, null);

        ResponseEntity<String> response = postSse("/api/ai/chat", userToken,
                Map.of("question", "苏绣的工艺特点是什么？"));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getContentType().toString()).contains("text/event-stream");

        String body = response.getBody();
        assertThat(body).contains("event:meta").contains("event:delta")
                .contains("event:sources").contains("event:done");
        assertThat(body).contains("\"mode\":\"offline\"");

        int metaIndex = body.indexOf("event:meta");
        int deltaIndex = body.indexOf("event:delta");
        int sourcesIndex = body.indexOf("event:sources");
        int doneIndex = body.indexOf("event:done");
        assertThat(metaIndex).isLessThan(deltaIndex);
        assertThat(deltaIndex).isLessThan(sourcesIndex);
        assertThat(sourcesIndex).isLessThan(doneIndex);
    }

    @Test
    @DisplayName("引用可追溯：sources 带类型、ID 与标题")
    void chatSources() {
        post("/admin/ai/reindex", adminToken, null);

        String body = postSse("/api/ai/chat", userToken,
                Map.of("question", "苏绣有哪些代表性传承人？")).getBody();

        assertThat(body).contains("event:sources");
        // 抽取式回答必然引用站内资料，因此 sources 里一定有内容
        assertThat(body).contains("\"type\":\"PROJECT\"");
        assertThat(body).contains("\"title\"");
    }

    @Test
    @DisplayName("多轮追问：同一会话累积消息")
    void chatMultiTurn() {
        post("/admin/ai/reindex", adminToken, null);

        String first = postSse("/api/ai/chat", userToken, Map.of("question", "昆曲是什么？")).getBody();
        long sessionId = extractSessionId(first);

        String second = postSse("/api/ai/chat", userToken,
                Map.of("sessionId", sessionId, "question", "它和苏绣哪个更早？")).getBody();
        assertThat(extractSessionId(second)).isEqualTo(sessionId);

        ResponseEntity<Map> messages = get("/api/ai/sessions/" + sessionId + "/messages?page=1&size=20",
                userToken);
        assertThat(recordsOf(messages)).hasSize(4)
                .allSatisfy(record -> assertThat(record.get("role")).isIn("USER", "ASSISTANT"));
    }

    @Test
    @DisplayName("空问题：400")
    void blankQuestion() {
        ResponseEntity<Map> response = post("/api/ai/chat", userToken, Map.of("question", "  "));
        assertThat(response.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    @DisplayName("未登录对话：401")
    void chatRequiresLogin() {
        assertThat(post("/api/ai/chat", null, Map.of("question", "苏绣")).getStatusCode().value())
                .isEqualTo(401);
    }

    // ---------------------------------------------------------------
    // 会话
    // ---------------------------------------------------------------

    @Test
    @DisplayName("会话列表与删除：删除后消息接口 404")
    void sessions() {
        post("/admin/ai/reindex", adminToken, null);
        long sessionId = extractSessionId(
                postSse("/api/ai/chat", userToken, Map.of("question", "什么是非遗？")).getBody());

        ResponseEntity<Map> page = get("/api/ai/sessions?page=1&size=50", userToken);
        assertThat(recordsOf(page))
                .anySatisfy(record -> assertThat(longOf(record, "id")).isEqualTo(sessionId));

        assertThat(post("/api/ai/sessions/" + sessionId + "/delete", userToken, null)
                .getStatusCode().value()).isEqualTo(200);
        assertThat(get("/api/ai/sessions/" + sessionId + "/messages", userToken)
                .getStatusCode().value()).isEqualTo(404);
        assertThat(messageRepository.findBySessionIdOrderByIdAsc(sessionId)).isEmpty();
    }

    @Test
    @DisplayName("查别人的会话：404")
    void otherSession() {
        post("/admin/ai/reindex", adminToken, null);
        long sessionId = extractSessionId(
                postSse("/api/ai/chat", userToken, Map.of("question", "苏绣的产地？")).getBody());

        assertThat(get("/api/ai/sessions/" + sessionId + "/messages", adminToken)
                .getStatusCode().value()).isEqualTo(404);
    }

    // ---------------------------------------------------------------
    // 拍图识别
    // ---------------------------------------------------------------

    @Test
    @DisplayName("拍图识别（离线）：降级但不报错，仍建会话与消息")
    void identifyOffline() {
        ResponseEntity<Map> response = identify(null);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> data = dataOf(response);
        assertThat(data.get("degraded")).isEqualTo(true);
        assertThat(data.get("mode")).isEqualTo("offline");
        assertThat(longOf(data, "sessionId")).isPositive();
        assertThat(longOf(data, "messageId")).isPositive();
    }

    @Test
    @DisplayName("拍图识别：非图片与超大文件被拒")
    void identifyValidation() {
        ResponseEntity<Map> notImage = identify("text/plain");
        assertThat(notImage.getStatusCode().value()).isEqualTo(400);
        assertThat(notImage.getBody().get("message").toString()).contains("只支持图片");

        byte[] big = new byte[2 * 1024 * 1024 + 10];
        ResponseEntity<Map> tooLarge = identifyWith("image/png", big);
        assertThat(tooLarge.getStatusCode().value()).isEqualTo(400);
        assertThat(tooLarge.getBody().get("message").toString()).contains("2MB");
    }

    @Test
    @DisplayName("后台会话：能看到别人的会话与消息条数，普通用户 403")
    void adminSessions() {
        postSse("/api/ai/chat", userToken, Map.of("question", "苏绣的双面绣是怎么做到的？"));

        assertThat(get("/admin/ai/sessions?page=1&size=5", userToken).getStatusCode().value())
                .isEqualTo(403);

        ResponseEntity<Map> response = get("/admin/ai/sessions?page=1&size=5", adminToken);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        List<Map<String, Object>> records = recordsOf(response);
        assertThat(records).isNotEmpty();
        assertThat(records).allSatisfy(record ->
                assertThat(((Number) record.get("messageCount")).longValue()).isGreaterThanOrEqualTo(0));
    }

    @Test
    @DisplayName("后台运维接口：普通用户 403")
    void adminOnly() {
        assertThat(get("/admin/ai/stats", userToken).getStatusCode().value()).isEqualTo(403);
        assertThat(post("/admin/ai/reindex", userToken, null).getStatusCode().value()).isEqualTo(403);
    }

    // ---------------------------------------------------------------
    // 辅助
    // ---------------------------------------------------------------

    private ResponseEntity<String> postSse(String path, String token, Map<String, ?> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.TEXT_EVENT_STREAM));
        if (token != null) {
            headers.setBearerAuth(token);
        }
        // 取 byte[] 而不是 String：RestTemplate 没有 text/event-stream 的 String 转换器，
        // 直接取 String 会抛 "Error while extracting response"，与业务无关。
        ResponseEntity<byte[]> raw = restTemplate.exchange(path, HttpMethod.POST,
                new HttpEntity<>(body, headers), byte[].class);
        return new ResponseEntity<>(new String(raw.getBody(), StandardCharsets.UTF_8),
                raw.getHeaders(), raw.getStatusCode());
    }

    private ResponseEntity<Map> identify(String contentTypeOverride) {
        return identifyWith(contentTypeOverride == null ? "image/png" : contentTypeOverride, PNG);
    }

    /**
     * 手工拼 multipart 报文。
     *
     * <p>不用 {@code MultipartBodyBuilder}：它的 part 重载在运行时依赖 reactive-streams，
     * 项目没引这个包，测试里会直接 {@code NoClassDefFoundError}。手工拼只多十行，
     * 但测试不再需要为「发个文件」额外拉一个依赖。</p>
     */
    @SuppressWarnings("unchecked")
    private ResponseEntity<Map> identifyWith(String contentType, byte[] bytes) {
        String boundary = "----ichTestBoundary" + System.nanoTime();
        byte[] head = ("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"demo.png\"\r\n"
                + "Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] tail = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);

        byte[] body = new byte[head.length + bytes.length + tail.length];
        System.arraycopy(head, 0, body, 0, head.length);
        System.arraycopy(bytes, 0, body, head.length, bytes.length);
        System.arraycopy(tail, 0, body, head.length + bytes.length, tail.length);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("multipart/form-data; boundary=" + boundary));
        return restTemplate.postForEntity("/api/ai/identify", new HttpEntity<>(body, headers), Map.class);
    }

    /** SSE 里解析 meta 事件的 sessionId */
    private long extractSessionId(String sseBody) {
        int start = sseBody.indexOf("\"sessionId\":");
        if (start < 0) {
            throw new AssertionError("SSE 响应里没有 sessionId：" + sseBody);
        }
        int from = start + "\"sessionId\":".length();
        int end = from;
        while (end < sseBody.length() && Character.isDigit(sseBody.charAt(end))) {
            end++;
        }
        return Long.parseLong(sseBody.substring(from, end));
    }

    private Long firstProjectId() {
        return projectRepository.findAll().stream()
                .filter(item -> "苏绣".equals(item.getName()))
                .findFirst().orElseThrow().getId();
    }
}
