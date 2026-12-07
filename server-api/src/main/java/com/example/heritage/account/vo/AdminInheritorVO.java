package com.example.heritage.account.vo;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 后台传承人审核列表项。
 *
 * <p>带上 {@code username} 与 {@code accountId}：审核时管理员要能看到
 * "这个档案属于哪个登录账号"，否则同名同姓时无法区分，也便于发现问题账号。</p>
 */
@Schema(description = "后台传承人档案")
public record AdminInheritorVO(

        @Schema(description = "档案 ID", example = "2")
        Long id,

        @Schema(description = "账号 ID", example = "5")
        Long accountId,

        @Schema(description = "登录用户名", example = "li33812")
        String username,

        @Schema(description = "真实姓名", example = "李慕白")
        String realName,

        @Schema(description = "性别", example = "MALE")
        Gender gender,

        @Schema(description = "出生日期", example = "1972-09-08")
        LocalDate birthDate,

        @Schema(description = "地区编码", example = "330100")
        String regionCode,

        @Schema(description = "从艺年限", example = "30")
        Integer practiceYears,

        @Schema(description = "从艺经历")
        String bio,

        @Schema(description = "审核状态", example = "PENDING")
        AuditStatus auditStatus,

        @Schema(description = "审核意见")
        String reviewComment,

        @Schema(description = "审核时间")
        Instant reviewedAt,

        @Schema(description = "提交时间", example = "2026-12-07T16:56:53+08:00")
        Instant createdAt
) {

    public static AdminInheritorVO of(InheritorProfile profile, String username) {
        return new AdminInheritorVO(profile.getId(), profile.getAccountId(), username,
                profile.getRealName(), profile.getGender(), profile.getBirthDate(), profile.getRegionCode(),
                profile.getPracticeYears(), profile.getBio(), profile.getAuditStatus(),
                profile.getReviewComment(), profile.getReviewedAt(), profile.getCreatedAt());
    }
}
