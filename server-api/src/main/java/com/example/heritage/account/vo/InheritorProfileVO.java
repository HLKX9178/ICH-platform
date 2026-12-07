package com.example.heritage.account.vo;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * 传承人档案（本人视角）。
 *
 * <p>包含审核意见与审核时间：被驳回时前端要能把"为什么没过"直接展示出来，
 * 否则用户只能反复试。</p>
 */
@Schema(description = "传承人档案")
public record InheritorProfileVO(

        @Schema(description = "档案 ID", example = "1")
        Long id,

        @Schema(description = "真实姓名", example = "陈守拙")
        String realName,

        @Schema(description = "性别", example = "MALE")
        Gender gender,

        @Schema(description = "出生日期", example = "1968-03-12")
        LocalDate birthDate,

        @Schema(description = "地区编码", example = "330100")
        String regionCode,

        @Schema(description = "从艺年限", example = "40")
        Integer practiceYears,

        @Schema(description = "从艺经历")
        String bio,

        @Schema(description = "荣誉")
        String honors,

        @Schema(description = "流派", example = "苏绣·平针")
        String styleSchool,

        @Schema(description = "头像相对路径")
        String avatar,

        @Schema(description = "审核状态", example = "PASSED")
        AuditStatus auditStatus,

        @Schema(description = "审核意见，驳回时必填", example = "材料不足以证明从艺经历，请补充")
        String reviewComment,

        @Schema(description = "审核时间", example = "2026-12-07T16:35:15+08:00")
        Instant reviewedAt,

        @Schema(description = "领域标签码", example = "[\"EMBROIDERY\"]")
        List<String> fieldCodes
) {

    public static InheritorProfileVO from(InheritorProfile profile, List<String> fieldCodes) {
        return new InheritorProfileVO(profile.getId(), profile.getRealName(), profile.getGender(),
                profile.getBirthDate(), profile.getRegionCode(), profile.getPracticeYears(),
                profile.getBio(), profile.getHonors(), profile.getStyleSchool(), profile.getAvatar(),
                profile.getAuditStatus(), profile.getReviewComment(), profile.getReviewedAt(),
                fieldCodes);
    }
}
