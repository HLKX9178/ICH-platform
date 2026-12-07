package com.example.heritage.product.dto;

import com.example.heritage.common.enums.AuditStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 管理员审核商品。
 *
 * <p>与作品审核同样的规则：结论只能是 PASSED 或 REJECTED，驳回必须写理由。
 * 重复定义而不是复用作品的 DTO：两者将来可能分别演进（商品可能要审资质），
 * 共用一个类反而会把两边的校验条件绑死。</p>
 */
@Schema(description = "审核商品")
public record ProductAuditDTO(

        @Schema(description = "审核结论，只能是 PASSED 或 REJECTED", example = "PASSED",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择审核结论")
        AuditStatus auditStatus,

        @Schema(description = "审核意见，驳回时必填", example = "封面与实物不符，请更换")
        @Size(max = 500, message = "审核意见不能超过 500 字")
        String reviewComment
) {
}
