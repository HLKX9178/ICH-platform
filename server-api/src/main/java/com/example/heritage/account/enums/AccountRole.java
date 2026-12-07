package com.example.heritage.account.enums;

/**
 * 账号角色。三种角色共用 {@code account} 表，靠该字段分流。
 *
 * <p>与 Spring Security 的 authority 对应关系：{@code ROLE_ + name()}，
 * 见 {@code JwtAuthenticationFilter}。新增角色时必须同步修改迁移脚本的 check 约束。</p>
 */
public enum AccountRole {
    USER,
    INHERITOR,
    ADMIN
}
