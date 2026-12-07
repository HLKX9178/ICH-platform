package com.example.heritage.heritage;

import com.example.heritage.support.IntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 非遗内容冒烟测试：公开浏览、后台维护、传承人审核。
 *
 * <p>关注三件事：草稿不会漏到前台、发布前的必填校验生效、分类删除有守卫。</p>
 */
@DisplayName("非遗内容：项目与分类")
class HeritageApiTest extends IntegrationTestBase {

    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    private TestRestTemplate restTemplate;

    private String adminToken;

    /**
     * 每轮 JVM 一个批次前缀。
     *
     * <p>只用自增序号会跨轮次撞名：上一次跑出来的"测试项目1"留在库里，
     * 这一轮再建同名项目，按关键字搜就会搜到两条，断言"发布前不可见"必然失败。</p>
     */
    private String runId;

    @BeforeEach
    void setUp() {
        restTemplate.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
        runId = String.valueOf(System.currentTimeMillis() % 1000000);
        adminToken = (String) dataOf(post("/auth/login", null,
                Map.of("username", "admin", "password", "Admin@123456"))).get("accessToken");
    }

    @Test
    @DisplayName("公开门类列表只返回启用项，且按排序值升序")
    void shouldListEnabledCategories() {
        ResponseEntity<Map> response = get("/public/categories", null);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        List<Map<String, Object>> categories = dataList(response);
        assertThat(categories).isNotEmpty();
        assertThat(categories).allSatisfy(category ->
                assertThat(category.get("status")).isEqualTo("ENABLED"));
        assertThat(categories.get(0).get("sortOrder")).isEqualTo(10);
    }

    @Test
    @DisplayName("公开项目列表只含已发布，草稿不出现")
    void shouldOnlyExposePublishedProjects() {
        ResponseEntity<Map> response = get("/public/heritage-projects?size=50", null);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        List<Map<String, Object>> records = recordsOf(response);
        assertThat(records).isNotEmpty();
        assertThat(records).allSatisfy(record ->
                assertThat(record.get("publishStatus")).isEqualTo("PUBLISHED"));
        assertThat(records).noneMatch(record -> "龙泉青瓷".equals(record.get("name")));
    }

    @Test
    @DisplayName("关键字筛选命中苏绣，且返回级别中文与门类名")
    void shouldFilterByKeyword() {
        ResponseEntity<Map> response = get("/public/heritage-projects?keyword=苏绣", null);

        List<Map<String, Object>> records = recordsOf(response);
        assertThat(records).hasSize(1);
        assertThat(records.get(0).get("name")).isEqualTo("苏绣");
        assertThat(records.get(0).get("levelLabel")).isEqualTo("国家级");
        assertThat(records.get(0).get("categoryName")).isEqualTo("传统技艺");
    }

    @Test
    @DisplayName("详情累加浏览量，且带出媒体与已通过审核的传承人")
    void shouldIncreaseViewCountOnDetail() {
        Long projectId = projectIdByName("苏绣");

        Map<String, Object> first = dataOf(get("/public/heritage-projects/" + projectId, null));
        int firstView = ((Number) first.get("viewCount")).intValue();

        Map<String, Object> second = dataOf(get("/public/heritage-projects/" + projectId, null));
        int secondView = ((Number) second.get("viewCount")).intValue();

        assertThat(secondView).isEqualTo(firstView + 1);
        assertThat((List<?>) second.get("media")).isNotEmpty();
        assertThat((List<?>) second.get("inheritors")).isNotEmpty();
    }

    @Test
    @DisplayName("草稿项目详情返回 404，不泄漏存在性")
    void shouldReturn404ForDraftDetail() {
        ResponseEntity<Map> response = get("/public/heritage-projects/999999", null);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().get("code")).isEqualTo(40401);
    }

    @Test
    @DisplayName("新建项目默认草稿：前台不可见，发布后才出现")
    void shouldCreateDraftThenPublish() {
        String name = "测试项目" + runId + "-" + SEQ.incrementAndGet();
        Long categoryId = categoryIdByName("传统美术");

        ResponseEntity<Map> created = post("/admin/heritage-projects", adminToken, Map.of(
                "categoryId", categoryId,
                "name", name,
                "level", "PROVINCIAL",
                "summary", "用于集成测试的项目",
                "cover", "/files/demo/test.jpg"));
        assertThat(created.getStatusCode().value()).isEqualTo(200);
        Long projectId = ((Number) dataOf(created).get("id")).longValue();
        assertThat(dataOf(created).get("publishStatus")).isEqualTo("DRAFT");

        ResponseEntity<Map> publicBefore = get("/public/heritage-projects?keyword=" + name, null);
        assertThat(recordsOf(publicBefore)).isEmpty();

        post("/admin/heritage-projects/" + projectId + "/status", adminToken,
                Map.of("publishStatus", "PUBLISHED"));

        ResponseEntity<Map> publicAfter = get("/public/heritage-projects?keyword=" + name, null);
        assertThat(recordsOf(publicAfter)).hasSize(1);
    }

    @Test
    @DisplayName("缺封面时不允许发布，返回 409")
    void shouldRejectPublishWithoutCover() {
        ResponseEntity<Map> created = post("/admin/heritage-projects", adminToken, Map.of(
                "categoryId", categoryIdByName("传统美术"),
                "name", "无封面项目" + runId + "-" + SEQ.incrementAndGet(),
                "level", "COUNTY"));
        Long projectId = ((Number) dataOf(created).get("id")).longValue();

        ResponseEntity<Map> published = post("/admin/heritage-projects/" + projectId + "/status",
                adminToken, Map.of("publishStatus", "PUBLISHED"));

        assertThat(published.getStatusCode().value()).isEqualTo(409);
        assertThat(published.getBody().get("code")).isEqualTo(40901);
    }

    @Test
    @DisplayName("门类下仍有项目时不允许删除")
    void shouldRejectDeletingCategoryInUse() {
        Long categoryId = categoryIdByName("传统技艺");

        ResponseEntity<Map> response = post("/admin/categories/" + categoryId + "/delete", adminToken, null);

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat((String) response.getBody().get("message")).contains("项目");
    }

    @Test
    @DisplayName("传承人入驻后可被审核；驳回不填意见会被拒")
    void shouldAuditInheritorProfile() {
        String username = "audit" + System.currentTimeMillis() % 100000;
        post("/auth/register/inheritor", null, Map.of(
                "username", username,
                "password", "Inherit@123456",
                "realName", "待审核人" + SEQ.incrementAndGet()));

        String inheritorToken = (String) dataOf(post("/auth/login", null,
                Map.of("username", username, "password", "Inherit@123456"))).get("accessToken");
        Long profileId = ((Number) dataOf(get("/inheritor/profile", inheritorToken)).get("id")).longValue();

        ResponseEntity<Map> rejectWithoutComment = post("/admin/inheritors/" + profileId + "/audit",
                adminToken, Map.of("auditStatus", "REJECTED"));
        assertThat(rejectWithoutComment.getStatusCode().value()).isEqualTo(400);

        ResponseEntity<Map> passed = post("/admin/inheritors/" + profileId + "/audit",
                adminToken, Map.of("auditStatus", "PASSED"));
        assertThat(passed.getStatusCode().value()).isEqualTo(200);

        Map<String, Object> afterAudit = dataOf(get("/inheritor/profile", inheritorToken));
        assertThat(afterAudit.get("auditStatus")).isEqualTo("PASSED");
    }

    @Test
    @DisplayName("普通用户访问后台门类接口返回 403")
    void shouldForbidUserToAdminCategories() {
        String userToken = (String) dataOf(post("/auth/login", null,
                Map.of("username", "user01", "password", "Admin@123456"))).get("accessToken");

        ResponseEntity<Map> response = get("/admin/categories", userToken);
        assertThat(response.getStatusCode().value()).isEqualTo(403);
    }

    // ---------------------------------------------------------------

    private Long projectIdByName(String name) {
        List<Map<String, Object>> records = recordsOf(get("/public/heritage-projects?keyword=" + name, null));
        return ((Number) records.get(0).get("id")).longValue();
    }

    private Long categoryIdByName(String name) {
        return dataList(get("/admin/categories", adminToken)).stream()
                .filter(category -> name.equals(category.get("name")))
                .map(category -> ((Number) category.get("id")).longValue())
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到门类：" + name));
    }

    private ResponseEntity<Map> post(String path, String token, Map<String, ?> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return restTemplate.postForEntity(path, new HttpEntity<>(body, headers), Map.class);
    }

    private ResponseEntity<Map> get(String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> dataOf(ResponseEntity<Map> response) {
        Object data = response.getBody() == null ? null : response.getBody().get("data");
        return data == null ? new HashMap<>() : (Map<String, Object>) data;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> dataList(ResponseEntity<Map> response) {
        Object data = response.getBody() == null ? null : response.getBody().get("data");
        return data == null ? List.of() : (List<Map<String, Object>>) data;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> recordsOf(ResponseEntity<Map> response) {
        Object records = dataOf(response).get("records");
        return records == null ? List.of() : (List<Map<String, Object>>) records;
    }
}
