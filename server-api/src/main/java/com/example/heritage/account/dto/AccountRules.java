package com.example.heritage.account.dto;

/**
 * 账号相关的校验规则常量。
 *
 * <p>抽成常量而不是每处写一遍正则：密码规则将来改（比如放宽到 32 位）时，
 * 注册、改密、管理员重置三处必须同时变，散着写必然漏一处。</p>
 */
public final class AccountRules {

    /**
     * 用户名：4–20 位字母、数字、下划线。
     * 不允许中文与空格——登录时要放进 URL 与日志，字符越简单越省事。
     */
    public static final String USERNAME_REGEX = "^[A-Za-z0-9_]{4,20}$";
    public static final String USERNAME_MESSAGE = "用户名需 4–20 位，仅限字母、数字、下划线";

    /**
     * 密码：8–20 位，必须同时含字母与数字，允许常见符号。
     *
     * <p>上限 20 不是安全考虑，而是 BCrypt 只取前 72 字节，
     * 允许超长密码会让用户误以为"越长越安全"，实际后半段被忽略。</p>
     */
    public static final String PASSWORD_REGEX =
            "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z0-9!@#$%^&*()_+=.,?-]{8,20}$";
    public static final String PASSWORD_MESSAGE = "密码需 8–20 位，且同时包含字母和数字";

    public static final String PHONE_REGEX = "^1[3-9]\\d{9}$";
    public static final String PHONE_MESSAGE = "请输入正确的 11 位手机号";

    private AccountRules() {
    }
}
