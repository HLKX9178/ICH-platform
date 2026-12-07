package com.example.heritage.content;

import com.example.heritage.account.repository.AccountRepository;
import com.example.heritage.content.entity.ActivitySignup;
import com.example.heritage.content.enums.SignupStatus;
import com.example.heritage.content.repository.ActivitySignupRepository;
import com.example.heritage.content.repository.ActivityRepository;
import com.example.heritage.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 资讯与活动测试：发布可见性、活动审核流转、报名名额、取消回补、签到时间窗、越权。
 *
 * <p>活动时间全部按"当前时刻 ± 偏移"生成，不写死日期：
 * 写死日期的用例过几个月就会因为"活动已结束"而假失败，而且是那种看不出原因的失败。</p>
 */
@DisplayName("资讯与活动")
class ContentApiTest extends ApiTestSupport {

    private static final AtomicInteger SEQ = new AtomicInteger();
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Autowired
    private ActivityRepository activityRepository;

    @Autowired
    private ActivitySignupRepository activitySignupRepository;

    @Autowired
    private AccountRepository accountRepository;

    private String adminToken;
    private String sellerToken;
    private String buyerToken;
    private String runId;

    @BeforeEach
    void setUp() {
        runId = String.valueOf(System.currentTimeMillis() % 1000000);
        adminToken = loginToken("admin", "Admin@123456");
        sellerToken = loginToken("inheritor01", "Admin@123456");
        buyerToken = loginToken("user01", "Admin@123456");
    }

    // ---------------------------------------------------------------
    // 资讯
    // ---------------------------------------------------------------

    @Test
    @DisplayName("前台资讯只含已发布，且置顶排在最前")
    void shouldExposeOnlyPublishedArticlesWithTopFirst() {
        List<Map<String, Object>> records = recordsOf(get("/public/articles?size=100", null));

        assertThat(records).isNotEmpty();
        assertThat(records).allSatisfy(record -> assertThat(record.get("publishStatus")).isEqualTo("PUBLISHED"));
        assertThat(records).noneMatch(record -> "龙泉青瓷：火与土的一千年（草稿）".equals(record.get("title")));
        assertThat(records.get(0).get("top")).isEqualTo(true);
    }

    @Test
    @DisplayName("草稿资讯前台 404、后台可见")
    void shouldHideDraftFromPublic() {
        long draftId = adminArticleId("龙泉青瓷：火与土的一千年（草稿）");

        ResponseEntity<Map> publicResponse = get("/public/articles/" + draftId, null);
        assertThat(publicResponse.getStatusCode().value()).isEqualTo(404);
        assertThat(publicResponse.getBody().get("code")).isEqualTo(40401);

        assertThat(dataOf(get("/admin/articles/" + draftId, adminToken)).get("publishStatus")).isEqualTo("DRAFT");
    }

    @Test
    @DisplayName("新建资讯是草稿，发布后前台可见且浏览量自增，下架后回到 404")
    void shouldFlowFromDraftToPublishedToOffline() {
        String title = "测试资讯" + runId + "-" + SEQ.incrementAndGet();
        ResponseEntity<Map> created = post("/admin/articles", adminToken, Map.of(
                "title", title,
                "summary", "测试集创建",
                "content", "<p>正文</p>",
                "author", "测试"));
        assertThat(created.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> article = dataOf(created);
        assertThat(article.get("publishStatus")).isEqualTo("DRAFT");
        long id = longOf(article, "id");

        // 草稿发布前没有正文校验的例外：这里正文已填，能直接发
        assertThat(post("/admin/articles/" + id + "/status", adminToken,
                Map.of("publishStatus", "PUBLISHED")).getStatusCode().value()).isEqualTo(200);

        Map<String, Object> first = dataOf(get("/public/articles/" + id, null));
        assertThat(first.get("title")).isEqualTo(title);
        int viewAfterFirst = ((Number) first.get("viewCount")).intValue();
        int viewAfterSecond = ((Number) dataOf(get("/public/articles/" + id, null)).get("viewCount")).intValue();
        assertThat(viewAfterSecond).isEqualTo(viewAfterFirst + 1);

        post("/admin/articles/" + id + "/status", adminToken, Map.of("publishStatus", "OFFLINE"));
        assertThat(get("/public/articles/" + id, null).getStatusCode().value()).isEqualTo(404);

        // 顺带清掉，避免后台列表越积越多
        post("/admin/articles/" + id + "/delete", adminToken, null);
    }

    @Test
    @DisplayName("没有正文不能发布")
    void shouldRejectPublishingWithoutContent() {
        String title = "空正文资讯" + runId;
        long id = longOf(dataOf(post("/admin/articles", adminToken, Map.of("title", title))), "id");

        ResponseEntity<Map> response = post("/admin/articles/" + id + "/status", adminToken,
                Map.of("publishStatus", "PUBLISHED"));
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().get("message")).isEqualTo("发布前请先填写正文");

        post("/admin/articles/" + id + "/delete", adminToken, null);
    }

    @Test
    @DisplayName("普通用户不能进后台资讯接口")
    void shouldRejectBuyerOnAdminArticleApi() {
        assertThat(get("/admin/articles", buyerToken).getStatusCode().value()).isEqualTo(403);
        assertThat(post("/admin/articles", buyerToken, Map.of("title", "x")).getStatusCode().value()).isEqualTo(403);
    }

    // ---------------------------------------------------------------
    // 活动
    // ---------------------------------------------------------------

    @Test
    @DisplayName("前台活动只含审核通过，并带阶段与可报名标记")
    void shouldExposeOnlyPassedActivities() {
        List<Map<String, Object>> records = recordsOf(get("/public/activities?size=100", null));

        assertThat(records).isNotEmpty();
        assertThat(records).allSatisfy(record -> {
            assertThat(record.get("auditStatus")).isEqualTo("PASSED");
            assertThat(record.get("stateLabel")).isNotNull();
            assertThat(record.get("remaining")).isNotNull();
        });
        assertThat(records).noneMatch(record -> "龙泉青瓷拉坯体验 · 陶艺工坊".equals(record.get("title")));
        // 不传 state 时默认不含已结束：列表按开始时间升序，历史场次会把第一页占满
        assertThat(records).noneMatch(record -> "苏绣藏品鉴赏（已结束）".equals(record.get("title")));
    }

    @Test
    @DisplayName("按 state 筛选：已结束的活动只在 ENDED 里")
    void shouldFilterByState() {
        List<Map<String, Object>> ended = recordsOf(get("/public/activities?size=100&state=ENDED", null));
        assertThat(ended).anyMatch(record -> "苏绣藏品鉴赏（已结束）".equals(record.get("title")));
        assertThat(ended).allSatisfy(record -> assertThat(record.get("state")).isEqualTo("ENDED"));

        List<Map<String, Object>> upcoming = recordsOf(get("/public/activities?size=100&state=UPCOMING", null));
        assertThat(upcoming).allSatisfy(record -> assertThat(record.get("state")).isEqualTo("UPCOMING"));
        assertThat(upcoming).noneMatch(record -> "苏绣藏品鉴赏（已结束）".equals(record.get("title")));
    }

    @Test
    @DisplayName("传承人发布活动：待审时前台不可见，审核通过后可见")
    void shouldFlowActivityThroughAudit() {
        long activityId = createActivity(sellerToken, "测试活动" + runId, 5, 7);

        assertThat(get("/public/activities/" + activityId, null).getStatusCode().value()).isEqualTo(404);
        assertThat(dataOf(get("/inheritor/activities/" + activityId, sellerToken)).get("auditStatus"))
                .isEqualTo("PENDING");

        ResponseEntity<Map> audit = post("/admin/activities/" + activityId + "/audit", adminToken,
                Map.of("auditStatus", "PASSED", "reviewComment", "信息完整"));
        assertThat(audit.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(get("/public/activities/" + activityId, null)).get("auditStatus")).isEqualTo("PASSED");
    }

    @Test
    @DisplayName("报名成功占名额；重复报名 40904；名额满后 409")
    void shouldSignupAndRejectDuplicateAndFull() {
        long activityId = createActivity(sellerToken, "单名额活动" + runId, 1, 7);
        approve(activityId);

        assertThat(post("/user/activities/" + activityId + "/signup", buyerToken, Map.of("remark", "靠窗"))
                .getStatusCode().value()).isEqualTo(200);
        assertThat(activityRepository.findById(activityId).orElseThrow().getSignupCount()).isEqualTo(1);

        ResponseEntity<Map> duplicate = post("/user/activities/" + activityId + "/signup", buyerToken, Map.of());
        assertThat(duplicate.getStatusCode().value()).isEqualTo(409);
        assertThat(duplicate.getBody().get("code")).isEqualTo(40904);

        String other = registerBuyer();
        ResponseEntity<Map> full = post("/user/activities/" + activityId + "/signup", other, Map.of());
        assertThat(full.getStatusCode().value()).isEqualTo(409);
        assertThat(full.getBody().get("message")).isEqualTo("名额已满");
        assertThat(activityRepository.findById(activityId).orElseThrow().getSignupCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("取消报名释放名额，且可以在窗口内重新报名")
    void shouldReleaseSeatOnCancel() {
        long activityId = createActivity(sellerToken, "取消活动" + runId, 3, 7);
        approve(activityId);

        long signupId = longOf(dataOf(post("/user/activities/" + activityId + "/signup", buyerToken, Map.of())), "id");
        assertThat(activityRepository.findById(activityId).orElseThrow().getSignupCount()).isEqualTo(1);

        ResponseEntity<Map> cancel = post("/user/signups/" + signupId + "/cancel", buyerToken, null);
        assertThat(dataOf(cancel).get("status")).isEqualTo("CANCELLED");
        assertThat(activityRepository.findById(activityId).orElseThrow().getSignupCount()).isZero();

        // 复用同一条记录重新报名，不插新行
        ResponseEntity<Map> again = post("/user/activities/" + activityId + "/signup", buyerToken, Map.of());
        assertThat(again.getStatusCode().value()).isEqualTo(200);
        assertThat(longOf(dataOf(again), "id")).isEqualTo(signupId);
        assertThat(activityRepository.findById(activityId).orElseThrow().getSignupCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("已结束的活动不能报名")
    void shouldRejectSignupAfterActivityEnded() {
        long activityId = createActivity(sellerToken, "过期活动" + runId, 5, -5);
        approve(activityId);

        ResponseEntity<Map> response = post("/user/activities/" + activityId + "/signup", buyerToken, Map.of());
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().get("message")).isEqualTo("报名已截止");
    }

    @Test
    @DisplayName("只有主办传承人能看名单，能签到；他人 403")
    void shouldRestrictSignupListToOwner() {
        long activityId = createActivity(sellerToken, "名单活动" + runId, 3, 7);
        approve(activityId);
        long signupId = longOf(dataOf(post("/user/activities/" + activityId + "/signup", buyerToken, Map.of())), "id");

        List<Map<String, Object>> list = recordsOf(
                get("/inheritor/activities/" + activityId + "/signups", sellerToken));
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get("signupNo")).isNotNull();
        assertThat(list.get(0).get("accountName")).isNotNull();

        String otherSeller = loginToken("inheritor02", "Admin@123456");
        ResponseEntity<Map> forbidden = get("/inheritor/activities/" + activityId + "/signups", otherSeller);
        assertThat(forbidden.getStatusCode().value()).isEqualTo(403);
        assertThat(forbidden.getBody().get("code")).isEqualTo(40302);
        assertThat(post("/inheritor/signups/" + signupId + "/checkin", otherSeller, null)
                .getStatusCode().value()).isEqualTo(403);
    }

    @Test
    @DisplayName("签到：活动尚未开始时 409；已结束的活动补签窗口也过了 409")
    void shouldRejectCheckInOutsideWindow() {
        long futureId = createActivity(sellerToken, "未开始活动" + runId, 3, 7);
        approve(futureId);
        long signupId = longOf(dataOf(post("/user/activities/" + futureId + "/signup", buyerToken, Map.of())), "id");

        ResponseEntity<Map> early = post("/inheritor/signups/" + signupId + "/checkin", sellerToken, null);
        assertThat(early.getStatusCode().value()).isEqualTo(409);
        assertThat(early.getBody().get("message")).asString().contains("签到尚未开始");

        // 已结束的活动不能通过接口报名，所以这里直接落一条报名记录，
        // 模拟"活动窗口内报的名，结束后才来补签"的场景
        long endedId = publicActivityId("苏绣藏品鉴赏（已结束）");
        long endedSignup = insertSignup(endedId, "user01");
        ResponseEntity<Map> late = post("/inheritor/signups/" + endedSignup + "/checkin", sellerToken, null);
        assertThat(late.getStatusCode().value()).isEqualTo(409);
        assertThat(late.getBody().get("message")).asString().contains("签到已结束");
    }

    @Test
    @DisplayName("修改已通过的活动会退回待审核")
    void shouldResetAuditWhenActivityUpdated() {
        long activityId = createActivity(sellerToken, "改稿活动" + runId, 5, 7);
        approve(activityId);

        java.util.Map<String, Object> body = activityBody("改稿活动" + runId + "（已改）", 5, 7);
        ResponseEntity<Map> updated = post("/inheritor/activities/" + activityId, sellerToken, body);
        assertThat(dataOf(updated).get("auditStatus")).isEqualTo("PENDING");
        assertThat(dataOf(updated).get("reviewComment")).isNull();
        assertThat(get("/public/activities/" + activityId, null).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    @DisplayName("时间窗非法与名额小于已报名人数都会被拒")
    void shouldRejectInvalidWindowAndCapacity() {
        Map<String, Object> badWindow = activityBody("时间倒置" + runId, 5, 7);
        badWindow.put("signupEnd", iso(Instant.now().plus(30, ChronoUnit.DAYS)));
        ResponseEntity<Map> response = post("/inheritor/activities", sellerToken, badWindow);
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("报名截止时间不能晚于活动结束时间");

        long activityId = createActivity(sellerToken, "名额收缩" + runId, 3, 7);
        approve(activityId);
        post("/user/activities/" + activityId + "/signup", buyerToken, Map.of());
        // 两个人报名后再把名额收缩到 1，才算"小于已报名人数"
        post("/user/activities/" + activityId + "/signup", registerBuyer(), Map.of());

        Map<String, Object> shrink = activityBody("名额收缩" + runId, 1, 7);
        ResponseEntity<Map> conflict = post("/inheritor/activities/" + activityId, sellerToken, shrink);
        assertThat(conflict.getStatusCode().value()).isEqualTo(409);
        assertThat(conflict.getBody().get("message")).asString().contains("名额不能小于已报名人数");
    }

    // ---------------------------------------------------------------

    /** 建一个活动：startDays 天后开始；报名窗口固定为"开始前 20 天 ~ 开始前 2 天" */
    private long createActivity(String token, String title, int capacity, int startDays) {
        ResponseEntity<Map> response = post("/inheritor/activities", token,
                activityBody(title, capacity, startDays));
        assertThat(response.getStatusCode().value())
                .withFailMessage("创建活动失败：%s", response.getBody())
                .isEqualTo(200);
        return longOf(dataOf(response), "id");
    }

    /**
     * 报名窗口按"活动开始前 20 天 ~ 开始前 2 天"推算。
     *
     * <p>不能用一个固定偏移量同时推开始与截止：那样做"过去的活动"时
     * 截止时间会早于开始时间，直接违反校验。</p>
     */
    private Map<String, Object> activityBody(String title, int capacity, int startDays) {
        Instant start = Instant.now().plus(startDays, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        Instant signupStart = start.minus(20, ChronoUnit.DAYS);
        Instant signupEnd = start.minus(2, ChronoUnit.DAYS);

        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("summary", "测试集创建");
        body.put("content", "<p>测试内容</p>");
        body.put("locationName", "测试工坊");
        body.put("address", "测试路 1 号");
        body.put("startTime", iso(start));
        body.put("endTime", iso(end));
        body.put("signupStart", iso(signupStart));
        body.put("signupEnd", iso(signupEnd));
        body.put("capacity", capacity);
        body.put("fee", 0);
        return body;
    }

    private void approve(long activityId) {
        assertThat(post("/admin/activities/" + activityId + "/audit", adminToken,
                Map.of("auditStatus", "PASSED")).getStatusCode().value()).isEqualTo(200);
    }

    private long adminArticleId(String title) {
        return recordsOf(get("/admin/articles?size=100&keyword=" + title, adminToken)).stream()
                .filter(item -> title.equals(item.get("title")))
                .map(item -> longOf(item, "id"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到资讯：" + title));
    }

    /**
     * 按标题找前台活动 ID。
     *
     * <p>默认列表已排除已结束的活动，所以这里带 {@code state=ENDED} 查一次，
     * 否则"已结束"那条永远找不到。</p>
     */
    private long publicActivityId(String title) {
        Map<String, Object> activity = recordsOf(get("/public/activities?size=100&state=ENDED", null)).stream()
                .filter(item -> title.equals(item.get("title")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到活动：" + title));
        return longOf(activity, "id");
    }

    private String registerBuyer() {
        String username = "sb" + runId + SEQ.incrementAndGet();
        ResponseEntity<Map> response = post("/auth/register", null, Map.of(
                "username", username, "password", "Buyer@123456", "nickname", "报名测试"));
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        return loginToken(username, "Buyer@123456");
    }

    private static String iso(Instant instant) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(instant.atZone(ZONE));
    }

    /**
     * 直接落库造一条报名记录，用于构造接口无法到达的状态。
     *
     * <p>测试库不清表，重复跑时会撞唯一键，所以先查后插。</p>
     */
    private long insertSignup(long activityId, String username) {
        Long accountId = accountRepository.findByUsername(username)
                .orElseThrow(() -> new AssertionError("账号不存在：" + username)).getId();
        return activitySignupRepository.findByActivityIdAndAccountId(activityId, accountId)
                .map(ActivitySignup::getId)
                .orElseGet(() -> {
                    ActivitySignup signup = new ActivitySignup();
                    signup.setActivityId(activityId);
                    signup.setAccountId(accountId);
                    signup.setSignupNo("T" + System.nanoTime());
                    signup.setStatus(SignupStatus.SIGNED_UP);
                    return activitySignupRepository.save(signup).getId();
                });
    }
}
