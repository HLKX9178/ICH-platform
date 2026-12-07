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
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 鉴权链路冒烟测试：登录、当前账号、越权、刷新轮换与重放。
 *
 * <p>这组用例覆盖规范里"必测的 4 组关键路径"中的鉴权一组。
 * 断言都落到 {@code code} 上，不只判 HTTP 200——只判 200 会把
 * "业务失败但状态码写错"的 bug 放过去。</p>
 */
@DisplayName("认证：登录与令牌轮换")
class AuthApiTest extends IntegrationTestBase {

    private static final String PASSWORD = "Admin@123456";

    @Autowired
    private TestRestTemplate restTemplate;

    /**
     * 换成 JDK 11+ 的 HttpClient。
     *
     * <p>默认的 HttpURLConnection 在"流式写请求体"时收到 401，会直接抛
     * "cannot retry due to server authentication, in streaming mode"。
     * 本组用例正要断言 401/403，必须绕开这个限制；
     * 用 JDK 自带客户端即可，不必引入 httpclient5。</p>
     */
    @BeforeEach
    void useJdkHttpClient() {
        restTemplate.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    @DisplayName("正确凭据登录返回 accessToken 与 HttpOnly Cookie")
    void shouldLoginAndSetCookie() {
        ResponseEntity<Map> response = login("admin", PASSWORD);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("code")).isEqualTo(0);

        Map<String, Object> data = dataOf(response);
        assertThat((String) data.get("accessToken")).hasSizeGreaterThan(20);
        assertThat(data.get("role")).isEqualTo("ADMIN");
        assertThat(data.get("expiresIn")).isEqualTo(900);

        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(cookies).isNotNull();
        String refreshCookie = cookies.stream()
                .filter(c -> c.startsWith("refresh_token="))
                .findFirst()
                .orElseThrow();
        assertThat(refreshCookie).contains("HttpOnly").contains("Path=/auth");
    }

    @Test
    @DisplayName("密码错误与用户不存在返回同一个错误码，不泄漏账号是否存在")
    void shouldNotRevealWhetherUsernameExists() {
        ResponseEntity<Map> wrongPassword = login("admin", "wrong-password");
        ResponseEntity<Map> noSuchUser = login("no-such-user-xyz", "whatever");

        assertThat(wrongPassword.getStatusCode().value()).isEqualTo(401);
        assertThat(noSuchUser.getStatusCode().value()).isEqualTo(401);
        assertThat(wrongPassword.getBody().get("code")).isEqualTo(40104);
        assertThat(noSuchUser.getBody().get("code")).isEqualTo(40104);
    }

    @Test
    @DisplayName("无 token 访问受保护接口返回 401 / 40101")
    void shouldRejectAnonymous() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/auth/me", Map.class);

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody().get("code")).isEqualTo(40101);
    }

    @Test
    @DisplayName("普通用户访问 /admin/** 返回 403 / 40301")
    void shouldForbidUserToAdminPath() {
        String userToken = (String) dataOf(login("user01", PASSWORD)).get("accessToken");

        ResponseEntity<Map> response = restTemplate.exchange("/admin/accounts", HttpMethod.GET,
                new HttpEntity<>(bearer(userToken)), Map.class);

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody().get("code")).isEqualTo(40301);
    }

    @Test
    @DisplayName("刷新后旧令牌被重用，判定重放并吊销该账号全部令牌")
    void shouldRevokeAllWhenRefreshTokenReplayed() {
        ResponseEntity<Map> loginResponse = login("user01", PASSWORD);
        String oldCookie = refreshCookieOf(loginResponse);

        ResponseEntity<Map> refreshed = refresh(oldCookie);
        assertThat(refreshed.getStatusCode().value()).isEqualTo(200);
        assertThat(refreshCookieOf(refreshed)).isNotEqualTo(oldCookie);

        // 重放旧令牌
        ResponseEntity<Map> replay = refresh(oldCookie);
        assertThat(replay.getStatusCode().value()).isEqualTo(401);

        // 新令牌也应被连带吊销
        ResponseEntity<Map> afterRevoke = refresh(refreshCookieOf(refreshed));
        assertThat(afterRevoke.getStatusCode().value()).isEqualTo(401);
    }

    private ResponseEntity<Map> login(String username, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        Map<String, String> body = Map.of("username", username, "password", password);
        return restTemplate.postForEntity("/auth/login", new HttpEntity<>(body, headers), Map.class);
    }

    private ResponseEntity<Map> refresh(String cookie) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.COOKIE, cookie);
        return restTemplate.postForEntity("/auth/refresh", new HttpEntity<>(null, headers), Map.class);
    }

    private HttpHeaders bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> dataOf(ResponseEntity<Map> response) {
        return (Map<String, Object>) response.getBody().get("data");
    }

    private String refreshCookieOf(ResponseEntity<Map> response) {
        return response.getHeaders().get(HttpHeaders.SET_COOKIE).stream()
                .filter(c -> c.startsWith("refresh_token="))
                .map(c -> c.split(";", 2)[0])
                .findFirst()
                .orElseThrow(() -> new AssertionError("响应未下发 refresh_token Cookie"));
    }
}
