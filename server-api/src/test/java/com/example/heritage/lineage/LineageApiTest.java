package com.example.heritage.lineage;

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
 * 师承谱系测试：星图数据、重复登记、成环拒绝、删除。
 *
 * <p>成环这条是重点：课程版只存关系不做校验，A→B→C→A 会让任何递归查询
 * 直接死循环。这里用真实数据验证拒绝逻辑生效。</p>
 */
@DisplayName("师承谱系")
class LineageApiTest extends ApiTestSupport {

    private static final AtomicInteger SEQ = new AtomicInteger();

    private String runId;
    private String adminToken;
    private long chenId;
    private long shenId;
    private long linId;

    @BeforeEach
    void setUp() {
        runId = String.valueOf(System.currentTimeMillis() % 1000000);
        adminToken = loginToken("admin", "Admin@123456");

        List<Map<String, Object>> inheritors = recordsOf(get("/public/inheritors?size=50", null));
        chenId = idByRealName(inheritors, "陈守拙");
        shenId = idByRealName(inheritors, "沈青禾");
        linId = idByRealName(inheritors, "林砚秋");
    }

    @Test
    @DisplayName("星图返回中心、两个徒弟与两条连线，方向为师父指向徒弟")
    void shouldReturnLineageGraph() {
        Map<String, Object> graph = dataOf(get("/public/inheritors/" + chenId + "/lineage?depth=2", null));

        assertThat(longOf(graph, "centerId")).isEqualTo(chenId);
        assertThat(graph.get("depth")).isEqualTo(2);

        List<Map<String, Object>> nodes = castList(graph.get("nodes"));
        assertThat(nodes).hasSizeGreaterThanOrEqualTo(3);
        assertThat(idsOf(nodes)).contains(chenId, shenId, linId);

        List<Map<String, Object>> apprentices = castList(graph.get("apprentices"));
        assertThat(idsOf(apprentices)).containsExactlyInAnyOrder(shenId, linId);
        assertThat(castList(graph.get("masters"))).isEmpty();

        List<Map<String, Object>> links = castList(graph.get("links"));
        assertThat(links).isNotEmpty();
        assertThat(links).allSatisfy(link -> {
            assertThat(idsOf(nodes)).contains(longOf(link, "source"), longOf(link, "target"));
            assertThat(longOf(link, "source")).isNotEqualTo(longOf(link, "target"));
        });
        assertThat(links).anySatisfy(link -> {
            assertThat(longOf(link, "source")).isEqualTo(chenId);
            assertThat(longOf(link, "target")).isEqualTo(shenId);
        });
    }

    @Test
    @DisplayName("未通过审核的传承人星图返回 404，不泄漏存在性")
    void shouldHideUnapprovedInheritorGraph() {
        long pendingId = registerPendingInheritor();

        ResponseEntity<Map> response = get("/public/inheritors/" + pendingId + "/lineage", null);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().get("code")).isEqualTo(40401);
    }

    @Test
    @DisplayName("重复登记同一对师承返回 409")
    void shouldRejectDuplicateRelation() {
        ResponseEntity<Map> response = post("/admin/lineage", adminToken, Map.of(
                "masterId", chenId, "apprenticeId", shenId, "startYear", 2012));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().get("code")).isEqualTo(40905);
    }

    @Test
    @DisplayName("会让师承成环的关系被拒绝，返回 40902")
    void shouldRejectCyclicRelation() {
        // 种子数据已有 陈守拙 → 林砚秋，此时再加 林砚秋 → 陈守拙 就闭成环
        ResponseEntity<Map> response = post("/admin/lineage", adminToken, Map.of(
                "masterId", linId, "apprenticeId", chenId, "startYear", 2020));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().get("code")).isEqualTo(40902);
    }

    @Test
    @DisplayName("师父与徒弟相同时返回 400")
    void shouldRejectSelfRelation() {
        ResponseEntity<Map> response = post("/admin/lineage", adminToken, Map.of(
                "masterId", chenId, "apprenticeId", chenId));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat((String) response.getBody().get("message")).contains("同一人");
    }

    @Test
    @DisplayName("徒弟尚未通过审核时不允许登记")
    void shouldRejectUnapprovedApprentice() {
        long pendingId = registerPendingInheritor();

        ResponseEntity<Map> response = post("/admin/lineage", adminToken, Map.of(
                "masterId", chenId, "apprenticeId", pendingId));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat((String) response.getBody().get("message")).contains("徒弟");
    }

    @Test
    @DisplayName("登记后可删除；重复删除返回 404")
    void shouldCreateThenDeleteRelation() {
        Map<String, Object> master = newPassedInheritor("师");
        Map<String, Object> apprentice = newPassedInheritor("徒");

        ResponseEntity<Map> created = post("/admin/lineage", adminToken, Map.of(
                "masterId", longOf(master, "id"),
                "apprenticeId", longOf(apprentice, "id"),
                "startYear", 2024,
                "relationNote", "集成测试登记的关系"));
        assertThat(created.getStatusCode().value()).isEqualTo(200);
        long relationId = longOf(dataOf(created), "id");

        ResponseEntity<Map> deleted = post("/admin/lineage/" + relationId + "/delete", adminToken, null);
        assertThat(deleted.getStatusCode().value()).isEqualTo(200);

        ResponseEntity<Map> deletedAgain = post("/admin/lineage/" + relationId + "/delete", adminToken, null);
        assertThat(deletedAgain.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    @DisplayName("普通用户不能登记师承关系")
    void shouldForbidUserToCreateRelation() {
        String userToken = loginToken("user01", "Admin@123456");

        ResponseEntity<Map> response = post("/admin/lineage", userToken, Map.of(
                "masterId", chenId, "apprenticeId", shenId));

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody().get("code")).isEqualTo(40301);
    }

    // ---------------------------------------------------------------

    /** 注册一个传承人但不审核，返回档案 ID */
    private long registerPendingInheritor() {
        String username = "pending" + runId + SEQ.incrementAndGet();
        post("/auth/register/inheritor", null, Map.of(
                "username", username,
                "password", "Inherit@123456",
                "realName", "待审传人" + SEQ.incrementAndGet()));
        String token = loginToken(username, "Inherit@123456");
        return longOf(dataOf(get("/inheritor/profile", token)), "id");
    }

    /** 注册并审核通过，返回档案 ID 与姓名 */
    private Map<String, Object> newPassedInheritor(String role) {
        String username = "lineage" + runId + SEQ.incrementAndGet();
        String realName = role + runId + SEQ.incrementAndGet();
        post("/auth/register/inheritor", null, Map.of(
                "username", username,
                "password", "Inherit@123456",
                "realName", realName));
        String token = loginToken(username, "Inherit@123456");
        long id = longOf(dataOf(get("/inheritor/profile", token)), "id");
        post("/admin/inheritors/" + id + "/audit", adminToken, Map.of("auditStatus", "PASSED"));
        return Map.of("id", id, "realName", realName);
    }

    private long idByRealName(List<Map<String, Object>> inheritors, String realName) {
        return inheritors.stream()
                .filter(item -> realName.equals(item.get("realName")))
                .map(item -> longOf(item, "id"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到传承人：" + realName));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castList(Object value) {
        return value == null ? List.of() : (List<Map<String, Object>>) value;
    }

    private List<Long> idsOf(List<Map<String, Object>> nodes) {
        return nodes.stream().map(node -> longOf(node, "id")).toList();
    }
}
