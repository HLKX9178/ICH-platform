package com.example.heritage.account.dto;

import com.example.heritage.common.enums.AuditStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 管理员审核传承人档案。
 *
 * <p>驳回时必须填意见：没有理由的驳回，用户只能反复试，
 * 最终会变成"随便填填碰运气"，审核也就失去意义。这条规则在 Service 里校验，
 * 因为它是跨字段约束，注解表达不了。</p>
 */
@Schema(description = "审核传承人档案")
public record InheritorAuditDTO(

        @Schema(description = "审核结论，只能是 PASSED 或 REJECTED", example = "PASSED")
        @NotNull(message = "请选择审核结论")
        AuditStatus auditStatus,

        @Schema(description = "审核意见，驳回时必填", example = "材料不足以证明从艺经历，请补充师承证明")
        @Size(max = 500, message = "审核意见不能超过 500 字")
        String reviewComment
) {
}
