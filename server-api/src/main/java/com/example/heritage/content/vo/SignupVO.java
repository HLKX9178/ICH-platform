package com.example.heritage.content.vo;

import com.example.heritage.content.entity.ActivitySignup;
import com.example.heritage.content.enums.SignupStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 报名记录。买家"我的报名"与卖家"报名名单"共用。
 *
 * <p>{@code accountName} 与 {@code phone} 是给卖家核验用的：
 * 现场要按姓名或手机号找人，所以这里返回原值，不做脱敏——
 * 买家手机号已经在下单场景里给过卖家，报名场景同理，脱敏反而让卖家没法联系。</p>
 */
@Schema(description = "报名记录")
public record SignupVO(

        @Schema(description = "报名 ID", example = "1")
        Long id,

        @Schema(description = "活动 ID", example = "1")
        Long activityId,

        @Schema(description = "活动标题", example = "苏绣双面绣体验课 · 平江路")
        String activityTitle,

        @Schema(description = "活动开始时间")
        Instant activityStartTime,

        @Schema(description = "报名号，现场核验用", example = "SU20261207000001")
        String signupNo,

        @Schema(description = "状态", example = "SIGNED_UP")
        SignupStatus status,

        @Schema(description = "状态中文", example = "已报名")
        String statusLabel,

        @Schema(description = "报名人账号 ID", example = "3")
        Long accountId,

        @Schema(description = "报名人显示名（昵称 > 用户名）", example = "演示用户")
        String accountName,

        @Schema(description = "联系电话；仅名单场景有值", example = "13800000000")
        String phone,

        @Schema(description = "备注")
        String remark,

        @Schema(description = "签到时间；未签到为 null")
        Instant checkedInAt,

        @Schema(description = "报名时间", example = "2026-12-07T18:00:00+08:00")
        Instant createdAt
) {

    public static SignupVO of(ActivitySignup signup, String activityTitle, Instant activityStartTime,
                              String accountName, String phone) {
        return new SignupVO(signup.getId(), signup.getActivityId(), activityTitle, activityStartTime,
                signup.getSignupNo(), signup.getStatus(), signup.getStatus().label(),
                signup.getAccountId(), accountName, phone, signup.getRemark(),
                signup.getCheckedInAt(), signup.getCreatedAt());
    }
}
