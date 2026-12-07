package com.example.heritage.security;

import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * 访问令牌的签发与校验。
 *
 * <p>只放"读 token"的能力，不查库：过滤器每请求调用一次，
 * 查库会把鉴权变成一次数据库往返。</p>
 *
 * <p>密钥长度在构造时校验，宁可在启动那一刻炸掉，也不要带着弱密钥上线。</p>
 */
@Service
public class JwtService {

    static final String CLAIM_ROLE = "role";

    private final SecretKey key;
    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        byte[] secretBytes = properties.secret().getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret 至少需要 32 字节，当前 " + secretBytes.length);
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
    }

    public String issueAccessToken(Long accountId, AccountRole role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(properties.issuer())
                .subject(String.valueOf(accountId))
                .claim(CLAIM_ROLE, role.name())
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.accessTtl())))
                // 显式指定 HS256：不写的话 jjwt 会按密钥长度自动升到 HS512，
                // "同样配置生成不同 alg"会让联调方和运维都困惑
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 校验并解析。签名错、过期、issuer 不符都会抛 {@link io.jsonwebtoken.JwtException}，
     * 由调用方区分"过期"与"无效"。
     */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(properties.issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long accessTtlSeconds() {
        return properties.accessTtl().toSeconds();
    }

    public JwtProperties properties() {
        return properties;
    }
}
