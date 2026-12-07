package com.example.heritage.security;

import com.example.heritage.account.enums.AccountRole;

/**
 * 已认证的调用者。
 *
 * <p>只带 accountId 与 role，不带整个实体：SecurityContext 会被复制到异步线程，
 * 放实体容易在会话外触发懒加载。</p>
 *
 * <p>需要昵称、头像等信息时，用这个 ID 现查，不要塞进 token 里——
 * 那会让用户改名后旧 token 显示旧名字。</p>
 */
public record LoginAccount(Long accountId, AccountRole role) {

    public boolean isAdmin() {
        return role == AccountRole.ADMIN;
    }
}
