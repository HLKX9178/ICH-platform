package com.example.heritage.common.enums;

/**
 * 通用启用状态：分类、字典等"可停用但不删除"的配置项共用。
 *
 * <p>与 {@link com.example.heritage.account.enums.AccountStatus} 分开：
 * 账号的"禁用"带安全语义（立即踢下线），配置项的"停用"只是不再展示，
 * 混用会让后来的人以为改配置也要吊销令牌。</p>
 */
public enum EnableStatus {
    ENABLED,
    DISABLED
}
