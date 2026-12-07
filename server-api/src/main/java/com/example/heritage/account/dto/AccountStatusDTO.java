package com.example.heritage.account.dto;

import com.example.heritage.account.enums.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 启用 / 禁用账号。
 *
 * <p>禁用后：登录被拒、刷新令牌立即吊销、已签发的 access 最多再活 15 分钟。
 * 不提供"删除账号"，历史订单、评论还要靠它关联。</p>
 */
@Schema(description = "变更账号状态")
public record AccountStatusDTO(

        @Schema(description = "目标状态", example = "DISABLED")
        @NotNull(message = "请选择状态")
        AccountStatus status
) {
}
