package com.example.heritage.account.vo;

import com.example.heritage.account.entity.Account;
import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.common.enums.AuditStatus;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 注册结果。
 *
 * <p>不直接返回登录态：注册成功后让前端跳登录页，比"注册即登录"更可控——
 * 否则用户会以为自己已经完成全部流程，而传承人其实还在待审核。</p>
 *
 * <p>{@code auditStatus} 只对传承人有值，普通用户为 null。</p>
 */
@Schema(description = "注册结果")
public record RegisterVO(

        @Schema(description = "账号 ID", example = "4")
        Long accountId,

        @Schema(description = "用户名", example = "user02")
        String username,

        @Schema(description = "角色", example = "USER")
        AccountRole role,

        @Schema(description = "传承人档案审核状态，普通用户为 null", example = "PENDING")
        AuditStatus auditStatus
) {

    public static RegisterVO of(Account account, AuditStatus auditStatus) {
        return new RegisterVO(account.getId(), account.getUsername(), account.getRole(), auditStatus);
    }
}
