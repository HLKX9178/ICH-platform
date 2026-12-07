package com.example.heritage.work;

import com.example.heritage.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 作品测试：前台可见性、归属校验、审核流转、热点坐标、代表作互斥。
 *
 * <p>所有会修改数据的用例都自带新注册的传承人，不去动种子数据——
 * 否则跑第二轮时状态已经被上一轮改过，断言必然飘。</p>
 */
@DisplayName("作品与热点")
class WorkApiTest extends ApiTestSupport {

    private static final AtomicInteger SEQ = new AtomicInteger();

    private String runId;
    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() {
        runId = String.valueOf(System.currentTimeMillis() % 1000000);
        adminToken = loginToken("admin", "Admin@123456");
        userToken = loginToken("user01", "Admin@123456");
    }

    @Test
    @DisplayName("公开作品列表只含已通过审核的作品")
    void shouldOnlyExposePassedWorks() {
        List<Map<String, Object>> records = recordsOf(get("/public/works?size=100", null));

        assertThat(records).isNotEmpty();
        assertThat(records).allSatisfy(record ->
                assertThat(record.get("auditStatus")).isEqualTo("PASSED"));
        assertThat(records).noneMatch(record -> "乱针绣·水巷".equals(record.get("title")));
    }

    @Test
    @DisplayName("作品详情带出图集与热点，并累加浏览量")
    void shouldReturnDetailWithImagesAndHotspots() {
        long inheritorId = inheritorIdByRealName("陈守拙");
        long workId = publicWorkId(inheritorId, "双面绣·猫");

        Map<String, Object> first = dataOf(get("/public/works/" + workId, null));
        int firstView = ((Number) first.get("viewCount")).intValue();
        assertThat(first.get("auditStatus")).isEqualTo("PASSED");
        assertThat(first.get("inheritor")).isNotNull();

        List<Map<String, Object>> images = castList(first.get("images"));
        assertThat(images).hasSize(2);
        assertThat(images.get(0).get("caption")).isEqualTo("正面·卧猫");

        List<Map<String, Object>> hotspots = castList(first.get("hotspots"));
        assertThat(hotspots).hasSize(2);
        assertThat(((Number) hotspots.get(0).get("xPercent")).doubleValue()).isEqualTo(42.5);

        Map<String, Object> second = dataOf(get("/public/works/" + workId, null));
        assertThat(((Number) second.get("viewCount")).intValue()).isEqualTo(firstView + 1);
    }

    @Test
    @DisplayName("待审核作品的前台详情返回 404")
    void shouldHidePendingWorkFromPublic() {
        List<Map<String, Object>> pending = recordsOf(
                get("/admin/works?auditStatus=PENDING&keyword=乱针绣", adminToken));
        assertThat(pending).isNotEmpty();
        long pendingId = longOf(pending.get(0), "id");

        ResponseEntity<Map> response = get("/public/works/" + pendingId, null);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().get("code")).isEqualTo(40401);
    }

    @Test
    @DisplayName("新作品为待审核：作者可见、前台不可见；审核通过后前台出现")
    void shouldFlowFromPendingToPassed() {
        Map<String, Object> author = newPassedInheritor();
        long workId = createWork(author, "测试作品" + runId, false);

        assertThat(dataOf(get("/inheritor/works/" + workId, tokenOf(author))).get("auditStatus"))
                .isEqualTo("PENDING");
        assertThat(publicWorksOf(longOf(author, "id"))).isEmpty();

        ResponseEntity<Map> audited = post("/admin/works/" + workId + "/audit", adminToken,
                Map.of("auditStatus", "PASSED"));
        assertThat(audited.getStatusCode().value()).isEqualTo(200);
        assertThat(publicWorksOf(longOf(author, "id"))).hasSize(1);
    }

    @Test
    @DisplayName("作者修改已通过的作品后，状态退回待审核并从前台消失")
    void shouldResetAuditStatusAfterEdit() {
        Map<String, Object> author = newPassedInheritor();
        String token = (String) author.get("token");
        long workId = createWork(author, "待改作品" + runId, false);
        post("/admin/works/" + workId + "/audit", adminToken, Map.of("auditStatus", "PASSED"));
        assertThat(publicWorksOf(longOf(author, "id"))).hasSize(1);

        ResponseEntity<Map> updated = post("/inheritor/works/" + workId, token, Map.of(
                "title", "改过的作品" + runId,
                "cover", "/files/demo/test.jpg",
                "summary", "改稿后应退回待审"));

        assertThat(updated.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> detail = dataOf(get("/inheritor/works/" + workId, token));
        assertThat(detail.get("auditStatus")).isEqualTo("PENDING");
        assertThat(detail.get("reviewComment")).isNull();
        assertThat(publicWorksOf(longOf(author, "id"))).isEmpty();
    }

    @Test
    @DisplayName("不能修改他人的作品，返回 403")
    void shouldRejectEditingOthersWork() {
        Map<String, Object> owner = newPassedInheritor();
        Map<String, Object> other = newPassedInheritor();
        long workId = createWork(owner, "别人的作品" + runId, false);

        ResponseEntity<Map> response = post("/inheritor/works/" + workId, tokenOf(other), Map.of(
                "title", "试图改标题" + runId,
                "cover", "/files/demo/test.jpg"));

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody().get("code")).isEqualTo(40302);
    }

    @Test
    @DisplayName("驳回必须填写意见；结论不能是 PENDING")
    void shouldValidateAuditInput() {
        Map<String, Object> author = newPassedInheritor();
        long workId = createWork(author, "待审核作品" + runId, false);

        ResponseEntity<Map> noComment = post("/admin/works/" + workId + "/audit", adminToken,
                Map.of("auditStatus", "REJECTED"));
        assertThat(noComment.getStatusCode().value()).isEqualTo(400);
        assertThat((String) noComment.getBody().get("message")).contains("审核意见");

        ResponseEntity<Map> backToPending = post("/admin/works/" + workId + "/audit", adminToken,
                Map.of("auditStatus", "PENDING"));
        assertThat(backToPending.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    @DisplayName("热点坐标超出 0–100 被拒绝；合法坐标可保存并在详情返回")
    void shouldValidateHotspotCoordinates() {
        Map<String, Object> author = newPassedInheritor();
        String token = (String) author.get("token");
        long workId = createWork(author, "带热点的作品" + runId, false);

        ResponseEntity<Map> invalid = post("/inheritor/works/" + workId + "/hotspots/save", token,
                Map.of("items", List.of(Map.of(
                        "xPercent", 120, "yPercent", 30, "title", "越界热点"))));
        assertThat(invalid.getStatusCode().value()).isEqualTo(400);

        ResponseEntity<Map> saved = post("/inheritor/works/" + workId + "/hotspots/save", token,
                Map.of("items", List.of(Map.of(
                        "xPercent", 12.34, "yPercent", 56.78, "title", "针脚", "description", "接针压色"))));
        assertThat(saved.getStatusCode().value()).isEqualTo(200);

        List<Map<String, Object>> hotspots = castList(
                dataOf(get("/inheritor/works/" + workId, token)).get("hotspots"));
        assertThat(hotspots).hasSize(1);
        assertThat(hotspots.get(0).get("title")).isEqualTo("针脚");
    }

    @Test
    @DisplayName("图集整组保存：后一次提交替换前一次")
    void shouldReplaceImages() {
        Map<String, Object> author = newPassedInheritor();
        String token = (String) author.get("token");
        long workId = createWork(author, "多图作品" + runId, false);

        post("/inheritor/works/" + workId + "/images/save", token, Map.of("items", List.of(
                Map.of("url", "/files/demo/a.jpg", "caption", "第一张"),
                Map.of("url", "/files/demo/b.jpg", "caption", "第二张"))));
        post("/inheritor/works/" + workId + "/images/save", token, Map.of("items", List.of(
                Map.of("url", "/files/demo/c.jpg", "caption", "唯一一张"))));

        List<Map<String, Object>> images = castList(
                dataOf(get("/inheritor/works/" + workId, token)).get("images"));
        assertThat(images).hasSize(1);
        assertThat(images.get(0).get("url")).isEqualTo("/files/demo/c.jpg");
    }

    @Test
    @DisplayName("代表作互斥：设为代表作时自动取消同一作者原有的代表作")
    void shouldKeepSingleRepresentative() {
        Map<String, Object> author = newPassedInheritor();
        String token = (String) author.get("token");

        long first = createWork(author, "代表作甲" + runId, true);
        long second = createWork(author, "代表作乙" + runId, true);

        assertThat(dataOf(get("/inheritor/works/" + first, token)).get("representative")).isEqualTo(false);
        assertThat(dataOf(get("/inheritor/works/" + second, token)).get("representative")).isEqualTo(true);
    }

    @Test
    @DisplayName("普通用户不能访问工作台作品接口")
    void shouldForbidUserToWorkbench() {
        ResponseEntity<Map> response = get("/inheritor/works", userToken);

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody().get("code")).isEqualTo(40301);
    }

    // ---------------------------------------------------------------

    private String tokenOf(Map<String, Object> author) {
        return (String) author.get("token");
    }

    private long createWork(Map<String, Object> author, String title, boolean representative) {
        ResponseEntity<Map> created = post("/inheritor/works", (String) author.get("token"), Map.of(
                "title", title,
                "cover", "/files/demo/test.jpg",
                "summary", "集成测试作品",
                "representative", representative));
        assertThat(created.getStatusCode().value()).isEqualTo(200);
        return longOf(dataOf(created), "id");
    }

    /** 注册并审核通过，返回档案 ID、登录 token */
    private Map<String, Object> newPassedInheritor() {
        String username = "work" + runId + SEQ.incrementAndGet();
        post("/auth/register/inheritor", null, Map.of(
                "username", username,
                "password", "Inherit@123456",
                "realName", "作品作者" + SEQ.incrementAndGet()));
        String token = loginToken(username, "Inherit@123456");
        long id = longOf(dataOf(get("/inheritor/profile", token)), "id");
        post("/admin/inheritors/" + id + "/audit", adminToken, Map.of("auditStatus", "PASSED"));
        return Map.of("id", id, "token", token);
    }

    private List<Map<String, Object>> publicWorksOf(long inheritorId) {
        return recordsOf(get("/public/works?size=50&inheritorId=" + inheritorId, null));
    }

    private long inheritorIdByRealName(String realName) {
        return recordsOf(get("/public/inheritors?size=50", null)).stream()
                .filter(item -> realName.equals(item.get("realName")))
                .map(item -> longOf(item, "id"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到传承人：" + realName));
    }

    private long publicWorkId(long inheritorId, String title) {
        return publicWorksOf(inheritorId).stream()
                .filter(item -> title.equals(item.get("title")))
                .map(item -> longOf(item, "id"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到作品：" + title));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castList(Object value) {
        return value == null ? List.of() : (List<Map<String, Object>>) value;
    }
}
