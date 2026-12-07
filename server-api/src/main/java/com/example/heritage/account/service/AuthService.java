package com.example.heritage.account.service;

import com.example.heritage.account.entity.Account;
import com.example.heritage.account.entity.AccountToken;
import com.example.heritage.account.repository.AccountRepository;
import com.example.heritage.account.vo.LoginVO;
import com.example.heritage.account.vo.MeVO;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.web.RequestMeta;
import com.example.heritage.security.JwtService;
import com.example.heritage.security.SecurityUtils;
import com.example.heritage.account.dto.LoginDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * 认证业务：登录、刷新、退出、当前账号。
 *
 * <p>几个刻意的选择：</p>
 * <ul>
 *   <li>用户名不存在与密码错误返回同一个错误码，避免接口变成"用户名探测器"；</li>
 *   <li>用户名不存在时也跑一次 BCrypt 比对，否则响应时间差本身就能暴露账号是否存在；</li>
 *   <li>刷新令牌一次性使用，检测到重放就吊销全部登录态。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /**
     * 用于"账号不存在"分支的占位哈希，使失败路径的耗时与正常路径接近。
     * 明文是随机串，永远不会与任何人的密码相同。
     */
    private static final String DUMMY_PASSWORD_HASH =
            "$2a$10$YYYngH3HcnlskVCl/TVP9uynnqe1R2Ob3yk.pOBV0zgy69KRLVCZa";

    private final AccountRepository accountRepository;
    private final AccountTokenService accountTokenService;
    private final LoginAttemptGuard loginAttemptGuard;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    /**
     * 登录结果：响应体与需要写进 Cookie 的刷新令牌。
     * 刷新令牌不进响应体，所以单独返回。
     */
    public record LoginResult(LoginVO body, String refreshToken) {
    }

    @Transactional
    public LoginResult login(LoginDTO dto, RequestMeta meta) {
        String username = dto.username().trim();
        loginAttemptGuard.checkAllowed(username, meta.ip());

        Account account = accountRepository.findByUsername(username).orElse(null);
        if (account == null) {
            // 与密码错误耗时对齐，避免通过响应时间枚举用户名
            passwordEncoder.matches(dto.password(), DUMMY_PASSWORD_HASH);
            loginAttemptGuard.recordFailure(username, meta.ip());
            throw BizException.of(ErrorCode.BAD_CREDENTIALS);
        }
        if (!account.isEnabled()) {
            throw BizException.of(ErrorCode.ACCOUNT_DISABLED);
        }
        if (!passwordEncoder.matches(dto.password(), account.getPasswordHash())) {
            loginAttemptGuard.recordFailure(username, meta.ip());
            throw BizException.of(ErrorCode.BAD_CREDENTIALS);
        }

        loginAttemptGuard.reset(username, meta.ip());
        account.setLastLoginAt(Instant.now());

        String refreshToken = accountTokenService.issue(account.getId(), meta);
        log.info("账号登录成功 accountId={} role={}", account.getId(), account.getRole());
        return new LoginResult(
                LoginVO.of(account, jwtService.issueAccessToken(account.getId(), account.getRole()),
                        jwtService.accessTtlSeconds()),
                refreshToken);
    }

    /**
     * 用刷新令牌换一对新令牌（轮换）。
     *
     * <p>旧令牌被再次使用视为泄漏：吊销该账号全部登录态，让真正的用户重新登录，
     * 攻击者拿到的令牌也随之失效。</p>
     */
    @Transactional
    public LoginResult refresh(String rawRefreshToken, RequestMeta meta) {
        AccountToken token = accountTokenService.findByRawToken(rawRefreshToken)
                .orElseThrow(() -> BizException.of(ErrorCode.UNAUTHORIZED));

        if (token.getRevokedAt() != null) {
            // 必须在独立事务里吊销，否则随下面的异常一起回滚
            accountTokenService.revokeAllInNewTransaction(token.getAccountId());
            throw BizException.of(ErrorCode.UNAUTHORIZED, "登录状态异常，请重新登录");
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw BizException.of(ErrorCode.TOKEN_EXPIRED);
        }

        Account account = accountRepository.findById(token.getAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.UNAUTHORIZED));
        if (!account.isEnabled()) {
            throw BizException.of(ErrorCode.ACCOUNT_DISABLED);
        }

        String newRefreshToken = accountTokenService.rotate(token, meta);
        return new LoginResult(
                LoginVO.of(account, jwtService.issueAccessToken(account.getId(), account.getRole()),
                        jwtService.accessTtlSeconds()),
                newRefreshToken);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        accountTokenService.revokeByRawToken(rawRefreshToken);
    }

    @Transactional(readOnly = true)
    public MeVO me() {
        Account account = accountRepository.findById(SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.UNAUTHORIZED));
        return MeVO.from(account);
    }

    /**
     * 刷新令牌有效期（秒），供 Controller 设置 Cookie 的 maxAge，
     * 保证 Cookie 生命周期与库中记录一致。
     */
    public long refreshTtlSeconds() {
        return accountTokenService.refreshTtlSeconds();
    }
}
