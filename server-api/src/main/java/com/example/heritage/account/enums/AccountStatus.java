package com.example.heritage.account.enums;

/**
 * 账号状态。账号不删除，只禁用。
 *
 * <p>禁用后：登录被拒（40103），刷新令牌立即失效；
 * 已签发的 access token 在剩余有效期（≤15 分钟）内仍可用，这是无状态 JWT 的固有代价。</p>
 */
public enum AccountStatus {
    ENABLED,
    DISABLED
}
