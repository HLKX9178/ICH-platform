package com.example.heritage.work.dto;

import com.example.heritage.common.enums.AuditStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 管理员审核作品。
 *
 * <p>结论只能是 PASSED 或 REJECTED：PENDING 是"作者刚提交"的状态，
 * 让管理员能把已通过的作品"审回待审"没有业务含义，要下架就用 REJECTED。</p>
 */
@Schema(description = "审核作品")
public record WorkAuditDTO(

        @Schema(description = "审核结论，只能是 PASSED 或 REJECTED", example = "PASSED",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择审核结论")
        AuditStatus auditStatus,

        @Schema(description = "审核意见，驳回时必填", example = "封面与作品不符，请更换")
        @Size(max = 500, message = "审核意见不能超过 500 字")
        String reviewComment
) {
}
