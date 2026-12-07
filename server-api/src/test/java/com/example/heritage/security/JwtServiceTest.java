package com.example.heritage.security;

import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 令牌签发与校验的单元测试，不启动 Spring 容器、不连数据库。
 *
 * <p>覆盖三个最容易出错的点：claim 能否原样读回、过期是否抛指定异常、换密钥后是否失效。</p>
 */
@DisplayName("JWT：签发与校验")
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-at-least-32-bytes-long!!";

    private JwtService serviceWith(Duration accessTtl) {
        return new JwtService(new JwtProperties(SECRET, accessTtl, Duration.ofDays(7), "ich-platform"));
    }

    @Test
    @DisplayName("签发的令牌能解析出账号与角色")
    void shouldCarryAccountAndRole() {
        JwtService jwtService = serviceWith(Duration.ofMinutes(15));

        String token = jwtService.issueAccessToken(42L, AccountRole.INHERITOR);
        Claims claims = jwtService.parse(token);

        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.get(JwtService.CLAIM_ROLE, String.class)).isEqualTo("INHERITOR");
        assertThat(claims.getIssuer()).isEqualTo("ich-platform");
    }

    @Test
    @DisplayName("过期令牌抛出 ExpiredJwtException，便于区分 40102 与 40101")
    void shouldThrowExpiredWhenTtlPassed() {
        JwtService jwtService = serviceWith(Duration.ofSeconds(-1));
        String token = jwtService.issueAccessToken(1L, AccountRole.USER);

        assertThatThrownBy(() -> jwtService.parse(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("换密钥后旧令牌不被接受")
    void shouldRejectTokenSignedByAnotherSecret() {
        JwtService issuer = serviceWith(Duration.ofMinutes(15));
        String token = issuer.issueAccessToken(1L, AccountRole.ADMIN);

        JwtService other = new JwtService(new JwtProperties(
                "another-secret-key-at-least-32-bytes-long!!!!", Duration.ofMinutes(15),
                Duration.ofDays(7), "ich-platform"));

        assertThatThrownBy(() -> other.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("密钥短于 32 字节时启动即失败，不带病运行")
    void shouldRejectShortSecret() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties(
                "too-short", Duration.ofMinutes(15), Duration.ofDays(7), "ich-platform")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("至少需要 32 字节");
    }
}
