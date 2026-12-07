package com.example.heritage.content.dto;

import com.example.heritage.common.enums.AuditStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 活动审核。
 */
@Schema(description = "审核活动")
public record ActivityAuditDTO(

        @Schema(description = "审核结论，只能是 PASSED 或 REJECTED", example = "PASSED",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择审核结论")
        AuditStatus auditStatus,

        @Schema(description = "审核意见，驳回时必填", example = "场地信息不完整，请补充门牌号")
        @Size(max = 500, message = "审核意见不能超过 500 字")
        String reviewComment
) {
}
