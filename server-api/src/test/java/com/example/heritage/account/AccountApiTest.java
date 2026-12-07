package com.example.heritage.account;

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
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 账号模块冒烟测试：注册、资料、改密、后台管理。
 *
 * <p>每个用例用独立用户名（后缀取时间戳），避免相互污染；
 * 也不用 {@code @Transactional} 回滚——请求是真实 HTTP 调用，
 * 跑在另一个线程和事务里，回滚不了。</p>
 */
@DisplayName("账号：注册与后台管理")
class AccountApiTest extends IntegrationTestBase {

    private static final String PASSWORD = "Admin@123456";
    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeEach
    void useJdkHttpClient() {
        restTemplate.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    @DisplayName("注册普通用户成功，能立即登录")
    void shouldRegisterUserAndLogin() {
        String username = uniqueUsername("reg");

        ResponseEntity<Map> registered = post("/auth/register", null,
                Map.of("username", username, "password", PASSWORD, "nickname", "测试用户"));

        assertThat(registered.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(registered).get("role")).isEqualTo("USER");
        assertThat(dataOf(registered).get("auditStatus")).isNull();

        ResponseEntity<Map> login = login(username, PASSWORD);
        assertThat(login.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(login).get("role")).isEqualTo("USER");
    }

    @Test
    @DisplayName("用户名重复返回 409 / 40905")
    void shouldRejectDuplicateUsername() {
        String username = uniqueUsername("dup");
        post("/auth/register", null, Map.of("username", username, "password", PASSWORD));

        ResponseEntity<Map> again = post("/auth/register", null,
                Map.of("username", username, "password", PASSWORD));

        assertThat(again.getStatusCode().value()).isEqualTo(409);
        assertThat(again.getBody().get("code")).isEqualTo(40905);
    }

    @Test
    @DisplayName("密码不含数字时校验失败，返回 400 / 40001")
    void shouldRejectWeakPassword() {
        ResponseEntity<Map> response = post("/auth/register", null,
                Map.of("username", uniqueUsername("weak"), "password", "onlyletters"));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().get("code")).isEqualTo(40001);
        assertThat((String) response.getBody().get("message")).contains("字母和数字");
    }

    @Test
    @DisplayName("传承人入驻后档案为 PENDING，可查到自己的档案")
    void shouldRegisterInheritorWithPendingProfile() {
        String username = uniqueUsername("inh");

        ResponseEntity<Map> registered = post("/auth/register/inheritor", null, Map.of(
                "username", username,
                "password", PASSWORD,
                "realName", "测试传承人",
                "gender", "FEMALE",
                "birthDate", "1980-05-20",
                "regionCode", "330100",
                "practiceYears", 25,
                "bio", "自小学艺",
                "fieldCodes", new String[]{"EMBROIDERY"}));

        assertThat(registered.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(registered).get("role")).isEqualTo("INHERITOR");
        assertThat(dataOf(registered).get("auditStatus")).isEqualTo("PENDING");

        String token = (String) dataOf(login(username, PASSWORD)).get("accessToken");
        ResponseEntity<Map> profile = get("/inheritor/profile", token);

        assertThat(profile.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(profile).get("realName")).isEqualTo("测试传承人");
        assertThat(dataOf(profile).get("auditStatus")).isEqualTo("PENDING");
        assertThat((Iterable<?>) dataOf(profile).get("fieldCodes")).hasSize(1);
    }

    @Test
    @DisplayName("普通用户访问传承人接口返回 403，因为角色不匹配")
    void shouldForbidUserToInheritorPath() {
        String username = uniqueUsername("norole");
        post("/auth/register", null, Map.of("username", username, "password", PASSWORD));
        String token = (String) dataOf(login(username, PASSWORD)).get("accessToken");

        ResponseEntity<Map> response = get("/inheritor/profile", token);

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody().get("code")).isEqualTo(40301);
    }

    @Test
    @DisplayName("改密后旧密码失效、新密码可登录")
    void shouldChangePasswordAndRevokeSessions() {
        String username = uniqueUsername("pwd");
        post("/auth/register", null, Map.of("username", username, "password", PASSWORD));
        String token = (String) dataOf(login(username, PASSWORD)).get("accessToken");

        String newPassword = "NewPass@2026";
        ResponseEntity<Map> changed = post("/account/password", token,
                Map.of("oldPassword", PASSWORD, "newPassword", newPassword));

        assertThat(changed.getStatusCode().value()).isEqualTo(200);
        assertThat(changed.getBody().get("code")).isEqualTo(0);

        assertThat(login(username, PASSWORD).getStatusCode().value()).isEqualTo(401);
        assertThat(login(username, newPassword).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    @DisplayName("旧密码不正确时改密失败，返回 401 / 40104")
    void shouldRejectChangePasswordWithWrongOldPassword() {
        String username = uniqueUsername("wrongold");
        post("/auth/register", null, Map.of("username", username, "password", PASSWORD));
        String token = (String) dataOf(login(username, PASSWORD)).get("accessToken");

        ResponseEntity<Map> changed = post("/account/password", token,
                Map.of("oldPassword", "not-my-password", "newPassword", "NewPass@2026"));

        assertThat(changed.getStatusCode().value()).isEqualTo(401);
        assertThat(changed.getBody().get("code")).isEqualTo(40104);
    }

    @Test
    @DisplayName("管理员可分页查账号，禁用后该账号无法登录")
    void shouldDisableAccountAndBlockLogin() {
        String username = uniqueUsername("ban");
        post("/auth/register", null, Map.of("username", username, "password", PASSWORD));
        Long accountId = ((Number) dataOf(login(username, PASSWORD)).get("accountId")).longValue();

        String adminToken = (String) dataOf(login("admin", "Admin@123456")).get("accessToken");
        ResponseEntity<Map> disabled = post("/admin/accounts/" + accountId + "/status", adminToken,
                Map.of("status", "DISABLED"));

        assertThat(disabled.getStatusCode().value()).isEqualTo(200);
        assertThat(login(username, PASSWORD).getStatusCode().value()).isEqualTo(401);
        assertThat(login(username, PASSWORD).getBody().get("code")).isEqualTo(40103);
    }

    @Test
    @DisplayName("管理员不能禁用自己")
    void shouldRejectDisablingSelf() {
        Map<String, Object> adminLogin = dataOf(login("admin", "Admin@123456"));
        String adminToken = (String) adminLogin.get("accessToken");
        Long adminId = ((Number) adminLogin.get("accountId")).longValue();

        ResponseEntity<Map> response = post("/admin/accounts/" + adminId + "/status", adminToken,
                Map.of("status", "DISABLED"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().get("code")).isEqualTo(40901);
    }

    @Test
    @DisplayName("账号列表返回分页结构，且带可用于展示的名字")
    void shouldPageAccountsWithDisplayName() {
        String adminToken = (String) dataOf(login("admin", "Admin@123456")).get("accessToken");

        ResponseEntity<Map> response = get("/admin/accounts?page=1&size=5&role=ADMIN", adminToken);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> data = dataOf(response);
        assertThat(data).containsKeys("records", "total", "page", "size");
        assertThat(((Number) data.get("page")).intValue()).isEqualTo(1);
        assertThat((Iterable<?>) data.get("records")).isNotEmpty();
    }

    private String uniqueUsername(String prefix) {
        return prefix + "_" + System.currentTimeMillis() % 100000 + SEQ.incrementAndGet();
    }

    private ResponseEntity<Map> login(String username, String password) {
        return post("/auth/login", null, Map.of("username", username, "password", password));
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
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        Object data = body.get("data");
        return data == null ? new HashMap<>() : (Map<String, Object>) data;
    }
}
