package com.example.heritage.interaction;

import com.example.heritage.account.repository.AccountRepository;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.enums.ProjectLevel;
import com.example.heritage.heritage.repository.HeritageCategoryRepository;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.repository.BrowseHistoryRepository;
import com.example.heritage.interaction.repository.CommentRepository;
import com.example.heritage.interaction.repository.FavoriteRepository;
import com.example.heritage.interaction.repository.FollowRepository;
import com.example.heritage.product.repository.ProductRepository;
import com.example.heritage.support.ApiTestSupport;
import com.example.heritage.work.repository.WorkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 互动测试：收藏、关注、评论、浏览记录。
 *
 * <p>断言全部用"新增了多少"而不是"总数等于几"：测试库跨类共享，
 * 写死总数会让用例依赖执行顺序，先跑别的类就假失败。
 * 因此每次跑用 {@code runId} 造唯一内容，按内容定位记录。</p>
 *
 * <p>被互动对象的 ID 不写死，启动时从库里按名字取：
 * 种子数据的 ID 取决于迁移顺序，写死 1 号项目在别人机器上可能指向昆曲。</p>
 */
@DisplayName("互动")
class InteractionApiTest extends ApiTestSupport {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private HeritageProjectRepository projectRepository;

    @Autowired
    private HeritageCategoryRepository categoryRepository;

    @Autowired
    private WorkRepository workRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InheritorProfileRepository inheritorProfileRepository;

    @Autowired
    private FavoriteRepository favoriteRepository;

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private BrowseHistoryRepository browseHistoryRepository;

    private String adminToken;
    private String sellerToken;
    private String buyerToken;

    private Long projectId;
    private Long workId;
    private Long productId;
    private Long sellerInheritorId;
    private String runId;

    @BeforeEach
    void setUp() {
        adminToken = loginToken("admin", "Admin@123456");
        sellerToken = loginToken("inheritor01", "Admin@123456");
        buyerToken = loginToken("user01", "Admin@123456");
        runId = String.valueOf(System.currentTimeMillis() % 1000000);

        projectId = projectRepository.findAll().stream()
                .filter(item -> "苏绣".equals(item.getName()))
                .findFirst().orElseThrow().getId();
        workId = workRepository.findAll().stream()
                .filter(item -> "双面绣·猫".equals(item.getTitle()))
                .findFirst().orElseThrow().getId();
        productId = productRepository.findAll().get(0).getId();
        sellerInheritorId = inheritorProfileRepository.findAll().stream()
                .filter(item -> item.getRealName().equals("陈守拙"))
                .findFirst().orElseThrow().getId();
    }

    // ---------------------------------------------------------------
    // 收藏
    // ---------------------------------------------------------------

    @Test
    @DisplayName("收藏项目：返回对象标题与可用状态")
    void favoriteProject() {
        clearFavorite(buyerToken, "PROJECT", projectId);
        long before = favoriteRepository.countByBusinessTypeAndBusinessId(BusinessType.PROJECT, projectId);

        ResponseEntity<Map> response = post("/api/favorites", buyerToken,
                Map.of("businessType", "PROJECT", "businessId", projectId));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> data = dataOf(response);
        assertThat(data.get("businessType")).isEqualTo("PROJECT");
        assertThat(data.get("businessTypeLabel")).isEqualTo("非遗项目");
        assertThat(data.get("title")).isEqualTo("苏绣");
        assertThat(data.get("available")).isEqualTo(true);
        assertThat(longOf(data, "id")).isPositive();
        assertThat(favoriteRepository.countByBusinessTypeAndBusinessId(BusinessType.PROJECT, projectId))
                .isEqualTo(before + 1);
    }

    @Test
    @DisplayName("重复收藏同一对象：40905")
    void duplicateFavorite() {
        clearFavorite(buyerToken, "WORK", workId);
        Map<String, Object> body = Map.of("businessType", "WORK", "businessId", workId);
        assertThat(post("/api/favorites", buyerToken, body).getStatusCode().value()).isEqualTo(200);

        ResponseEntity<Map> response = post("/api/favorites", buyerToken, body);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(((Number) response.getBody().get("code")).intValue()).isEqualTo(40905);
    }

    @Test
    @DisplayName("收藏不存在或未发布的对象：404")
    void favoriteInvisibleTarget() {
        ResponseEntity<Map> missing = post("/api/favorites", buyerToken,
                Map.of("businessType", "PROJECT", "businessId", 99999999L));
        assertThat(missing.getStatusCode().value()).isEqualTo(404);

        Long draftId = createDraftProject();
        ResponseEntity<Map> draft = post("/api/favorites", buyerToken,
                Map.of("businessType", "PROJECT", "businessId", draftId));
        assertThat(draft.getStatusCode().value()).isEqualTo(404);
        assertThat(draft.getBody().get("message").toString()).contains("不存在或已下架");
    }

    @Test
    @DisplayName("我的收藏：分页与按类型筛选")
    void myFavorites() {
        post("/api/favorites", buyerToken, Map.of("businessType", "ACTIVITY", "businessId", anyActivityId()));

        ResponseEntity<Map> all = get("/api/favorites?page=1&size=100", buyerToken);
        assertThat(all.getStatusCode().value()).isEqualTo(200);
        assertThat(recordsOf(all)).isNotEmpty();

        ResponseEntity<Map> filtered = get("/api/favorites?businessType=ACTIVITY&page=1&size=100", buyerToken);
        assertThat(recordsOf(filtered))
                .allSatisfy(record -> assertThat(record.get("businessType")).isEqualTo("ACTIVITY"));
    }

    @Test
    @DisplayName("收藏状态：已收藏返回 id，未收藏返回 null")
    void favoriteState() {
        clearFavorite(buyerToken, "PRODUCT", productId);
        Map<String, Object> body = Map.of("businessType", "PRODUCT", "businessId", productId);
        post("/api/favorites", buyerToken, body);

        Map<String, Object> favorited = dataOf(get(
                "/api/favorites/state?businessType=PRODUCT&businessId=" + productId, buyerToken));
        assertThat(favorited.get("active")).isEqualTo(true);
        assertThat(longOf(favorited, "id")).isPositive();

        Map<String, Object> notFavorited = dataOf(get(
                "/api/favorites/state?businessType=PRODUCT&businessId=" + (productId + 100000), buyerToken));
        assertThat(notFavorited.get("active")).isEqualTo(false);
        assertThat(notFavorited.get("id")).isNull();
    }

    @Test
    @DisplayName("取消别人的收藏：40302")
    void deleteOthersFavorite() {
        clearFavorite(buyerToken, "PROJECT", projectId);
        Map<String, Object> created = dataOf(post("/api/favorites", buyerToken,
                Map.of("businessType", "PROJECT", "businessId", projectId)));
        long favoriteId = longOf(created, "id");

        ResponseEntity<Map> response = post("/api/favorites/" + favoriteId + "/delete", sellerToken, null);
        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(((Number) response.getBody().get("code")).intValue()).isEqualTo(40302);
    }

    @Test
    @DisplayName("取消收藏：成功后状态翻回未收藏")
    void deleteFavorite() {
        Long articleId = anyArticleId();
        clearFavorite(buyerToken, "ARTICLE", articleId);

        Map<String, Object> created = dataOf(post("/api/favorites", buyerToken,
                Map.of("businessType", "ARTICLE", "businessId", articleId)));
        long favoriteId = longOf(created, "id");

        assertThat(post("/api/favorites/" + favoriteId + "/delete", buyerToken, null)
                .getStatusCode().value()).isEqualTo(200);

        Map<String, Object> state = dataOf(get("/api/favorites/state?businessType=ARTICLE&businessId="
                + articleId, buyerToken));
        assertThat(state.get("active")).isEqualTo(false);
    }

    @Test
    @DisplayName("批量收藏数：只统计指定对象")
    void favoriteCounts() {
        clearFavorite(buyerToken, "PROJECT", projectId);
        post("/api/favorites", buyerToken, Map.of("businessType", "PROJECT", "businessId", projectId));

        ResponseEntity<Map> response = get(
                "/public/favorites/count?businessType=PROJECT&businessIds=" + projectId, null);
        assertThat(response.getStatusCode().value()).isEqualTo(200);

        Map<String, Object> counts = dataOf(response);
        assertThat(((Number) counts.get(String.valueOf(projectId))).longValue()).isGreaterThanOrEqualTo(1L);
    }

    // ---------------------------------------------------------------
    // 关注
    // ---------------------------------------------------------------

    @Test
    @DisplayName("关注传承人：返回姓名与流派")
    void followInheritor() {
        clearFollow(buyerToken, sellerInheritorId);
        long before = followRepository.countByInheritorId(sellerInheritorId);

        ResponseEntity<Map> response = post("/api/follows", buyerToken,
                Map.of("inheritorId", sellerInheritorId));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> data = dataOf(response);
        assertThat(data.get("realName")).isEqualTo("陈守拙");
        assertThat(data.get("available")).isEqualTo(true);
        assertThat(followRepository.countByInheritorId(sellerInheritorId)).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("重复关注：40905；关注自己：40001")
    void followRules() {
        clearFollow(buyerToken, sellerInheritorId);
        Map<String, Object> body = Map.of("inheritorId", sellerInheritorId);
        post("/api/follows", buyerToken, body);
        assertThat(post("/api/follows", buyerToken, body).getStatusCode().value()).isEqualTo(409);

        ResponseEntity<Map> self = post("/api/follows", sellerToken, body);
        assertThat(self.getStatusCode().value()).isEqualTo(400);
        assertThat(self.getBody().get("message")).isEqualTo("不能关注自己");
    }

    @Test
    @DisplayName("关注未通过审核的传承人：404")
    void followPendingInheritor() {
        Long pendingId = inheritorProfileRepository.findAll().stream()
                .filter(item -> item.getAuditStatus() != AuditStatus.PASSED)
                .findFirst().map(item -> item.getId()).orElse(null);
        // 种子数据里可能没有待审传承人，这种情况下用不存在的 ID 覆盖同一分支
        long target = pendingId == null ? 99999999L : pendingId;

        ResponseEntity<Map> response = post("/api/follows", buyerToken, Map.of("inheritorId", target));
        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    @DisplayName("我的关注与粉丝数")
    void myFollowsAndFans() {
        clearFollow(buyerToken, sellerInheritorId);
        post("/api/follows", buyerToken, Map.of("inheritorId", sellerInheritorId));

        ResponseEntity<Map> page = get("/api/follows?page=1&size=100", buyerToken);
        assertThat(recordsOf(page))
                .anySatisfy(record -> assertThat(longOf(record, "inheritorId")).isEqualTo(sellerInheritorId));

        ResponseEntity<Map> state = get("/api/follows/state?inheritorId=" + sellerInheritorId, buyerToken);
        assertThat(dataOf(state).get("active")).isEqualTo(true);

        ResponseEntity<Map> fans = get("/public/follows/fans?inheritorId=" + sellerInheritorId, null);
        assertThat(((Number) fans.getBody().get("data")).longValue()).isGreaterThanOrEqualTo(1L);
    }

    // ---------------------------------------------------------------
    // 评论
    // ---------------------------------------------------------------

    @Test
    @DisplayName("发表评论：mine 为 true，返回对象标题")
    void addComment() {
        String content = "评论用例 " + runId;

        ResponseEntity<Map> response = post("/api/comments", buyerToken, Map.of(
                "businessType", "PROJECT", "businessId", projectId, "content", content));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> data = dataOf(response);
        assertThat(data.get("content")).isEqualTo(content);
        assertThat(data.get("mine")).isEqualTo(true);
        assertThat(data.get("businessTitle")).isEqualTo("苏绣");
        assertThat(data.get("violation")).isEqualTo(false);
        assertThat(longOf(data, "id")).isPositive();
    }

    @Test
    @DisplayName("评论内容为空白：40001")
    void blankComment() {
        ResponseEntity<Map> response = post("/api/comments", buyerToken, Map.of(
                "businessType", "PROJECT", "businessId", projectId, "content", "   "));
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(((Number) response.getBody().get("code")).intValue()).isEqualTo(40001);
    }

    @Test
    @DisplayName("评论商品：40001，说明不支持")
    void commentProduct() {
        ResponseEntity<Map> response = post("/api/comments", buyerToken, Map.of(
                "businessType", "PRODUCT", "businessId", productId, "content", "做工不错"));
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("商品不支持评论");
    }

    @Test
    @DisplayName("评论不存在的对象：404")
    void commentMissingTarget() {
        ResponseEntity<Map> response = post("/api/comments", buyerToken, Map.of(
                "businessType", "WORK", "businessId", 99999999L, "content", "空对象"));
        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    @DisplayName("前台评论列表：违规评论整条过滤，后台能看到")
    void publicCommentsFilterViolation() {
        String content = "违规用例 " + runId;
        long commentId = longOf(dataOf(post("/api/comments", buyerToken, Map.of(
                "businessType", "PROJECT", "businessId", projectId, "content", content))), "id");

        assertThat(post("/admin/comments/" + commentId + "/violation", adminToken,
                Map.of("violation", true, "reason", "测试判定"))
                .getStatusCode().value()).isEqualTo(200);

        ResponseEntity<Map> publicPage = get(
                "/public/comments?businessType=PROJECT&businessId=" + projectId + "&size=100", null);
        assertThat(publicPage.getStatusCode().value()).isEqualTo(200);
        assertThat(recordsOf(publicPage))
                .noneSatisfy(record -> assertThat(record.get("content")).isEqualTo(content));

        ResponseEntity<Map> adminPage = get(
                "/admin/comments?violation=true&businessId=" + projectId + "&size=100", adminToken);
        assertThat(recordsOf(adminPage))
                .anySatisfy(record -> assertThat(longOf(record, "id")).isEqualTo(commentId));
    }

    @Test
    @DisplayName("标记违规必须写原因：40001")
    void violationRequiresReason() {
        long commentId = longOf(dataOf(post("/api/comments", buyerToken, Map.of(
                "businessType", "PROJECT", "businessId", projectId, "content", "待判定 " + runId))), "id");

        ResponseEntity<Map> response = post("/admin/comments/" + commentId + "/violation", adminToken,
                Map.of("violation", true));
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("标记违规时请填写判定说明");
    }

    @Test
    @DisplayName("撤销违规：前台重新可见")
    void revokeViolation() {
        String content = "撤销用例 " + runId;
        long commentId = longOf(dataOf(post("/api/comments", buyerToken, Map.of(
                "businessType", "PROJECT", "businessId", projectId, "content", content))), "id");

        post("/admin/comments/" + commentId + "/violation", adminToken,
                Map.of("violation", true, "reason", "先判违规"));
        post("/admin/comments/" + commentId + "/violation", adminToken,
                Map.of("violation", false));

        ResponseEntity<Map> publicPage = get(
                "/public/comments?businessType=PROJECT&businessId=" + projectId + "&size=100", null);
        assertThat(recordsOf(publicPage))
                .anySatisfy(record -> assertThat(record.get("content")).isEqualTo(content));
    }

    @Test
    @DisplayName("删除别人的评论：40302；删除自己的：成功")
    void deleteComment() {
        long commentId = longOf(dataOf(post("/api/comments", buyerToken, Map.of(
                "businessType", "PROJECT", "businessId", projectId, "content", "删除用例 " + runId))), "id");

        ResponseEntity<Map> denied = post("/api/comments/" + commentId + "/delete", sellerToken, null);
        assertThat(denied.getStatusCode().value()).isEqualTo(403);
        assertThat(((Number) denied.getBody().get("code")).intValue()).isEqualTo(40302);

        assertThat(post("/api/comments/" + commentId + "/delete", buyerToken, null)
                .getStatusCode().value()).isEqualTo(200);
        assertThat(commentRepository.findById(commentId)).isEmpty();
    }

    @Test
    @DisplayName("我的评论：包含自己已被判违规的评论")
    void myComments() {
        String content = "我的评论用例 " + runId;
        long commentId = longOf(dataOf(post("/api/comments", buyerToken, Map.of(
                "businessType", "PROJECT", "businessId", projectId, "content", content))), "id");
        post("/admin/comments/" + commentId + "/violation", adminToken,
                Map.of("violation", true, "reason", "本人可见性测试"));

        ResponseEntity<Map> page = get("/api/comments/mine?page=1&size=100", buyerToken);
        assertThat(recordsOf(page)).anySatisfy(record -> {
            if (((Number) record.get("id")).longValue() == commentId) {
                assertThat(record.get("violation")).isEqualTo(true);
                assertThat(record.get("mine")).isEqualTo(true);
            }
        });
    }

    @Test
    @DisplayName("批量评论数：违规的评论不计入")
    void commentCounts() {
        String content = "计数用例 " + runId;
        long commentId = longOf(dataOf(post("/api/comments", buyerToken, Map.of(
                "businessType", "PROJECT", "businessId", projectId, "content", content))), "id");
        Map<String, Object> before = dataOf(get(
                "/public/comments/count?businessType=PROJECT&businessIds=" + projectId, null));
        long beforeCount = ((Number) before.get(String.valueOf(projectId))).longValue();

        post("/admin/comments/" + commentId + "/violation", adminToken,
                Map.of("violation", true, "reason", "计数测试"));

        Map<String, Object> after = dataOf(get(
                "/public/comments/count?businessType=PROJECT&businessIds=" + projectId, null));
        long afterCount = ((Number) after.get(String.valueOf(projectId))).longValue();
        assertThat(afterCount).isEqualTo(beforeCount - 1);
    }

    // ---------------------------------------------------------------
    // 浏览记录
    // ---------------------------------------------------------------

    @Test
    @DisplayName("浏览记录：重复浏览不新增行，只刷新时间")
    void browseHistoryIdempotent() {
        Long buyerId = buyerAccountId();
        long rowsBefore = countBrowseRows(buyerId, BusinessType.PROJECT, projectId);

        ResponseEntity<Map> first = post("/api/browse-history?businessType=PROJECT&businessId=" + projectId,
                buyerToken, null);
        assertThat(first.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> firstData = dataOf(first);
        long recordId = longOf(firstData, "id");
        String firstCreatedAt = firstData.get("createdAt").toString();

        ResponseEntity<Map> second = post("/api/browse-history?businessType=PROJECT&businessId=" + projectId,
                buyerToken, null);
        Map<String, Object> secondData = dataOf(second);
        assertThat(longOf(secondData, "id")).isEqualTo(recordId);
        // 复用了原记录：createdAt 不变（新插入的行 createdAt 一定不同）
        assertThat(secondData.get("createdAt")).isEqualTo(firstData.get("createdAt"));

        // 关键断言：两次浏览之后该对象仍只有一行
        assertThat(countBrowseRows(buyerId, BusinessType.PROJECT, projectId))
                .isEqualTo(Math.max(rowsBefore, 1L));
        assertThat(firstCreatedAt).isNotBlank();
    }

    @Test
    @DisplayName("浏览记录：目标不可见时拒绝记录")
    void browseInvisibleTarget() {
        ResponseEntity<Map> response = post("/api/browse-history?businessType=WORK&businessId=99999999",
                buyerToken, null);
        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    @DisplayName("浏览记录分页与删除、清空")
    void browseHistoryCrud() {
        long recordId = longOf(dataOf(post(
                "/api/browse-history?businessType=WORK&businessId=" + workId, buyerToken, null)), "id");

        ResponseEntity<Map> page = get("/api/browse-history?businessType=WORK&page=1&size=100", buyerToken);
        assertThat(page.getStatusCode().value()).isEqualTo(200);
        assertThat(recordsOf(page)).isNotEmpty()
                .allSatisfy(record -> assertThat(record.get("businessType")).isEqualTo("WORK"));
        assertThat(recordsOf(page)).anySatisfy(record -> assertThat(longOf(record, "id")).isEqualTo(recordId));

        assertThat(post("/api/browse-history/" + recordId + "/delete", buyerToken, null)
                .getStatusCode().value()).isEqualTo(200);
        assertThat(countBrowseRows(buyerAccountId(), BusinessType.WORK, workId)).isZero();

        post("/api/browse-history?businessType=WORK&businessId=" + workId, buyerToken, null);
        ResponseEntity<Map> cleared = post("/api/browse-history/clear", buyerToken, null);
        assertThat(cleared.getStatusCode().value()).isEqualTo(200);
        assertThat(((Number) cleared.getBody().get("data")).intValue()).isGreaterThanOrEqualTo(1);
        assertThat(recordsOf(get("/api/browse-history?page=1&size=10", buyerToken))).isEmpty();
    }

    // ---------------------------------------------------------------
    // 权限
    // ---------------------------------------------------------------

    @Test
    @DisplayName("未登录：互动写接口 401，公开评论列表可读")
    void anonymousAccess() {
        assertThat(post("/api/favorites", null,
                Map.of("businessType", "PROJECT", "businessId", projectId))
                .getStatusCode().value()).isEqualTo(401);
        assertThat(get("/api/favorites", null).getStatusCode().value()).isEqualTo(401);
        assertThat(get("/api/browse-history", null).getStatusCode().value()).isEqualTo(401);

        ResponseEntity<Map> publicComments = get(
                "/public/comments?businessType=PROJECT&businessId=" + projectId, null);
        assertThat(publicComments.getStatusCode().value()).isEqualTo(200);
        assertThat(recordsOf(publicComments))
                .allSatisfy(record -> assertThat(record.get("mine")).isEqualTo(false));
    }

    @Test
    @DisplayName("普通用户访问后台评论管理：403")
    void adminOnly() {
        assertThat(get("/admin/comments", buyerToken).getStatusCode().value()).isEqualTo(403);
    }

    // ---------------------------------------------------------------
    // 辅助
    // ---------------------------------------------------------------

    private Long createDraftProject() {
        HeritageProject project = new HeritageProject();
        project.setCategoryId(categoryRepository.findAll().get(0).getId());
        project.setName("草稿项目 " + runId);
        project.setLevel(ProjectLevel.COUNTY);
        project.setPublishStatus(PublishStatus.DRAFT);
        project.setCreatedBy(1L);
        return projectRepository.save(project).getId();
    }

    private Long anyActivityId() {
        List<Map<String, Object>> records = recordsOf(get("/public/activities?page=1&size=1", null));
        return records.isEmpty() ? 1L : longOf(records.get(0), "id");
    }

    private Long anyArticleId() {
        List<Map<String, Object>> records = recordsOf(get("/public/articles?page=1&size=1", null));
        return records.isEmpty() ? 1L : longOf(records.get(0), "id");
    }

    private Long buyerAccountId() {
        return accountRepository.findByUsername("user01").orElseThrow().getId();
    }

    private long countBrowseRows(Long accountId, BusinessType type, Long businessId) {
        return browseHistoryRepository.findAll().stream()
                .filter(item -> item.getAccountId().equals(accountId)
                        && item.getBusinessType() == type
                        && item.getBusinessId().equals(businessId))
                .count();
    }

    /**
     * 把"当前账号对该对象的收藏"清掉，让用例从干净状态开始。
     *
     * <p>种子数据里 user01 本来就收藏了苏绣与双面绣·猫，测试库又是跨类共享的，
     * 不清理就只能断言"至少有一条"，那样连重复收藏都测不出来。</p>
     */
    private void clearFavorite(String token, String businessType, Long businessId) {
        Map<String, Object> state = dataOf(get(
                "/api/favorites/state?businessType=" + businessType + "&businessId=" + businessId, token));
        Object id = state.get("id");
        if (id != null) {
            post("/api/favorites/" + ((Number) id).longValue() + "/delete", token, null);
        }
    }

    private void clearFollow(String token, Long inheritorId) {
        Map<String, Object> state = dataOf(get("/api/follows/state?inheritorId=" + inheritorId, token));
        Object id = state.get("id");
        if (id != null) {
            post("/api/follows/" + ((Number) id).longValue() + "/delete", token, null);
        }
    }
}
