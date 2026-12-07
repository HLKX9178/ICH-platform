package com.example.heritage.support;

import org.junit.jupiter.api.BeforeEach;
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

/**
 * 接口测试的公共脚手架：发请求、取 data、取分页 records。
 *
 * <p>这些方法与业务无关，抽出来是为了让每个测试类只写断言。
 * 注意仍用 JDK 的 {@link JdkClientHttpRequestFactory}：本机代理对
 * 简单 HTTP 客户端的 POST 不友好，之前已经踩过一次。</p>
 */
public abstract class ApiTestSupport extends IntegrationTestBase {

    @Autowired
    protected TestRestTemplate restTemplate;

    @BeforeEach
    void configureHttpClient() {
        restTemplate.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    /** 用账号密码换 access token；失败时抛出带响应的断言错误，避免后续空指针 */
    protected String loginToken(String username, String password) {
        ResponseEntity<Map> response = post("/auth/login", null,
                Map.of("username", username, "password", password));
        Object token = dataOf(response).get("accessToken");
        if (token == null) {
            throw new AssertionError("登录失败：" + username + " -> " + response.getBody());
        }
        return (String) token;
    }

    protected ResponseEntity<Map> post(String path, String token, Map<String, ?> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return restTemplate.postForEntity(path, new HttpEntity<>(body, headers), Map.class);
    }

    protected ResponseEntity<Map> get(String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
    }

    @SuppressWarnings("unchecked")
    protected Map<String, Object> dataOf(ResponseEntity<Map> response) {
        Object data = response.getBody() == null ? null : response.getBody().get("data");
        return data == null ? new HashMap<>() : (Map<String, Object>) data;
    }

    @SuppressWarnings("unchecked")
    protected List<Map<String, Object>> dataList(ResponseEntity<Map> response) {
        Object data = response.getBody() == null ? null : response.getBody().get("data");
        return data == null ? List.of() : (List<Map<String, Object>>) data;
    }

    @SuppressWarnings("unchecked")
    protected List<Map<String, Object>> recordsOf(ResponseEntity<Map> response) {
        Object records = dataOf(response).get("records");
        return records == null ? List.of() : (List<Map<String, Object>>) records;
    }

    protected long longOf(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) {
            throw new AssertionError("响应里没有字段 " + key + "：" + data);
        }
        return ((Number) value).longValue();
    }
}
