package com.example.heritage.heritage;

import com.example.heritage.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 项目时空卡：公开读取、后台整组保存、可见性。
 *
 * <p>只测这四件事：草稿不漏到前台、节点按 sortOrder 返回、整组覆盖真的覆盖、
 * 校验与权限拦得住。时间轴的展示（地图、刻度）是前端的事，不在后端测。</p>
 */
@DisplayName("非遗内容：项目时空卡")
class TimelineApiTest extends ApiTestSupport {

    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() {
        adminToken = loginToken("admin", "Admin@123456");
        userToken = loginToken("user01", "Admin@123456");
    }

    @Test
    @DisplayName("公开时间轴：苏绣有起源地与按序节点")
    void shouldReturnSeededTimeline() {
        long projectId = idByName("苏绣");

        ResponseEntity<Map> response = get("/public/heritage-projects/" + projectId + "/timeline", null);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> data = dataOf(response);
        @SuppressWarnings("unchecked")
        Map<String, Object> origin = (Map<String, Object>) data.get("origin");
        assertThat(origin.get("regionCode")).isEqualTo("320500");
        assertThat(origin.get("era")).isEqualTo("宋代");
        assertThat(origin.get("lng")).isNotNull();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> events = (List<Map<String, Object>>) data.get("events");
        assertThat(events).hasSizeGreaterThanOrEqualTo(3);
        List<Integer> sorts = events.stream().map(event -> ((Number) event.get("sortOrder")).intValue()).toList();
        assertThat(sorts).isSorted();
        assertThat(events.get(0).get("era")).isEqualTo("宋代");
    }

    @Test
    @DisplayName("草稿项目的时空卡：前台 404，后台可读")
    void draftIsHiddenFromPublic() {
        long draftId = idByName("龙泉青瓷");

        assertThat(get("/public/heritage-projects/" + draftId + "/timeline", null)
                .getStatusCode().value()).isEqualTo(404);

        ResponseEntity<Map> adminView = get("/admin/heritage-projects/" + draftId + "/timeline", adminToken);
        assertThat(adminView.getStatusCode().value()).isEqualTo(200);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> events = (List<Map<String, Object>>) dataOf(adminView).get("events");
        assertThat(events).hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    @DisplayName("不存在的项目：读写都 404")
    void unknownProject() {
        assertThat(get("/public/heritage-projects/999999/timeline", null)
                .getStatusCode().value()).isEqualTo(404);
        assertThat(post("/admin/heritage-projects/999999/timeline/save", adminToken,
                Map.of("items", List.of(event("宋代", "标题"))))
                .getStatusCode().value()).isEqualTo(404);
    }

    @Test
    @DisplayName("整组保存：覆盖旧节点、按 sortOrder 返回、空数组即清空")
    void saveReplacesAll() {
        long projectId = createPublishedProject();

        ResponseEntity<Map> first = post("/admin/heritage-projects/" + projectId + "/timeline/save", adminToken,
                Map.of("items", List.of(
                        event("宋代", "起源"),
                        event("当代", "入名录"))));
        assertThat(first.getStatusCode().value()).isEqualTo(200);
        assertThat(eventsOf(first)).hasSize(2)
                .extracting(item -> item.get("title"))
                .containsExactly("起源", "入名录");

        // 第二次只留一条：整组覆盖，不是追加
        ResponseEntity<Map> second = post("/admin/heritage-projects/" + projectId + "/timeline/save", adminToken,
                Map.of("items", List.of(event("明代", "中间节点"))));
        assertThat(eventsOf(second)).hasSize(1);

        // 前台读到的就是覆盖后的结果
        assertThat(eventsOf(get("/public/heritage-projects/" + projectId + "/timeline", null)))
                .hasSize(1)
                .allSatisfy(item -> assertThat(item.get("title")).isEqualTo("中间节点"));

        // 传空数组 = 清空，前端据此隐藏整块
        assertThat(eventsOf(post("/admin/heritage-projects/" + projectId + "/timeline/save", adminToken,
                Map.of("items", List.of())))).isEmpty();
    }

    @Test
    @DisplayName("项目未填起源地：不返回 origin 空对象，避免前端把地图定到 (0,0)")
    void originMissingWhenProjectHasNone() {
        long projectId = createPublishedProject();

        Map<String, Object> data = dataOf(get("/public/heritage-projects/" + projectId + "/timeline", null));
        assertThat(data.get("origin")).isNull();
        assertThat(data).containsKey("events");
    }

    @Test
    @DisplayName("坐标不填时空值返回，由前端回落起源地")
    void coordinatesAreOptional() {
        long projectId = createPublishedProject();
        Map<String, Object> item = event("宋代", "无坐标节点");
        item.remove("lng");
        item.remove("lat");

        ResponseEntity<Map> response = post("/admin/heritage-projects/" + projectId + "/timeline/save",
                adminToken, Map.of("items", List.of(item)));
        assertThat(eventsOf(response).get(0).get("lng")).isNull();
    }

    @Test
    @DisplayName("校验：年代为空、经度越界都 400")
    void validation() {
        long projectId = createPublishedProject();

        Map<String, Object> noEra = event(" ", "缺年代");
        assertThat(post("/admin/heritage-projects/" + projectId + "/timeline/save", adminToken,
                Map.of("items", List.of(noEra))).getStatusCode().value()).isEqualTo(400);

        Map<String, Object> badLng = event("宋代", "经度越界");
        badLng.put("lng", 200);
        assertThat(post("/admin/heritage-projects/" + projectId + "/timeline/save", adminToken,
                Map.of("items", List.of(badLng))).getStatusCode().value()).isEqualTo(400);
    }

    @Test
    @DisplayName("权限：普通用户读写后台时空卡都 403")
    void adminOnly() {
        long projectId = idByName("苏绣");
        assertThat(get("/admin/heritage-projects/" + projectId + "/timeline", userToken)
                .getStatusCode().value()).isEqualTo(403);
        assertThat(post("/admin/heritage-projects/" + projectId + "/timeline/save", userToken,
                Map.of("items", List.of(event("宋代", "越权"))))
                .getStatusCode().value()).isEqualTo(403);
    }

    // ---------------------------------------------------------------

    /** 每次新建一条独立项目，避免测试之间互相覆盖时间轴 */
    private long createPublishedProject() {
        long categoryId = idOfFirstCategory();
        Map<String, Object> body = new HashMap<>();
        body.put("categoryId", categoryId);
        body.put("name", "时空卡测试项目 " + System.nanoTime());
        body.put("level", "COUNTY");
        body.put("summary", "自动化测试创建");
        body.put("cover", "/files/demo/test-cover.jpg");

        ResponseEntity<Map> created = post("/admin/heritage-projects", adminToken, body);
        assertThat(created.getStatusCode().value()).isEqualTo(200);
        long id = longOf(dataOf(created), "id");

        post("/admin/heritage-projects/" + id + "/status", adminToken,
                Map.of("publishStatus", "PUBLISHED"));
        return id;
    }

    private long idOfFirstCategory() {
        List<Map<String, Object>> categories = dataList(get("/public/categories", null));
        return longOf(categories.get(0), "id");
    }

    /** 用后台列表查：草稿项目在前台列表里看不到，但本测试要读它的时间轴 */
    private long idByName(String name) {
        List<Map<String, Object>> records = recordsOf(
                get("/admin/heritage-projects?size=100", adminToken));
        return records.stream()
                .filter(record -> name.equals(record.get("name")))
                .map(record -> longOf(record, "id"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("种子项目不存在：" + name));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> eventsOf(ResponseEntity<Map> response) {
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        return (List<Map<String, Object>>) dataOf(response).get("events");
    }

    private Map<String, Object> event(String era, String title) {
        Map<String, Object> item = new HashMap<>();
        item.put("era", era);
        item.put("title", title);
        item.put("yearLabel", "约 " + era);
        item.put("description", "测试节点");
        item.put("lng", 120.5853);
        item.put("lat", 31.2989);
        item.put("imageUrl", "/files/demo/timeline-test.jpg");
        return item;
    }
}
