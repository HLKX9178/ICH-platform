package com.example.heritage.content.vo;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.content.entity.Activity;
import com.example.heritage.content.enums.ActivityState;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 活动详情。
 *
 * <p>{@code mySignup} 是"当前登录者在这个活动上的报名记录"，未登录或没报过为 null。
 * 有了它，详情页不必再单独请求一次"我报了吗"，少一个往返也就少一次状态不一致。</p>
 */
@Schema(description = "活动详情")
public record ActivityDetailVO(

        @Schema(description = "活动 ID", example = "1")
        Long id,

        @Schema(description = "标题")
        String title,

        @Schema(description = "封面图")
        String cover,

        @Schema(description = "简介")
        String summary,

        @Schema(description = "富文本详情")
        String content,

        @Schema(description = "主办传承人档案 ID", example = "1")
        Long inheritorId,

        @Schema(description = "主办传承人姓名", example = "陈守拙")
        String inheritorName,

        @Schema(description = "关联项目 ID")
        Long projectId,

        @Schema(description = "关联项目名称")
        String projectName,

        @Schema(description = "场地名称")
        String locationName,

        @Schema(description = "详细地址")
        String address,

        @Schema(description = "经度（GCJ-02）", example = "120.632")
        BigDecimal lng,

        @Schema(description = "纬度（GCJ-02）", example = "31.317")
        BigDecimal lat,

        @Schema(description = "开始时间", example = "2026-12-17T09:00:00+08:00")
        Instant startTime,

        @Schema(description = "结束时间", example = "2026-12-17T12:00:00+08:00")
        Instant endTime,

        @Schema(description = "报名开始时间")
        Instant signupStart,

        @Schema(description = "报名截止时间")
        Instant signupEnd,

        @Schema(description = "名额上限", example = "20")
        Integer capacity,

        @Schema(description = "已报名人数", example = "1")
        Integer signupCount,

        @Schema(description = "剩余名额", example = "19")
        Integer remaining,

        @Schema(description = "费用（元）", example = "128.00")
        BigDecimal fee,

        @Schema(description = "咨询电话")
        String contact,

        @Schema(description = "审核状态", example = "PASSED")
        AuditStatus auditStatus,

        @Schema(description = "审核意见")
        String reviewComment,

        @Schema(description = "审核时间")
        Instant reviewedAt,

        @Schema(description = "所处阶段", example = "UPCOMING")
        ActivityState state,

        @Schema(description = "阶段中文", example = "即将开始")
        String stateLabel,

        @Schema(description = "当前是否可报名", example = "true")
        Boolean signupOpen,

        @Schema(description = "当前登录者的报名记录；未登录或未报名为 null")
        SignupVO mySignup,

        @Schema(description = "发布时间", example = "2026-12-07T10:00:00+08:00")
        Instant createdAt
) {

    public static ActivityDetailVO of(Activity activity, String projectName, String inheritorName,
                                      Instant now, boolean signupOpen, SignupVO mySignup) {
        ActivityState state = ActivityState.of(now, activity.getStartTime(), activity.getEndTime());
        int remaining = Math.max(0, activity.getCapacity() - activity.getSignupCount());
        return new ActivityDetailVO(activity.getId(), activity.getTitle(), activity.getCover(),
                activity.getSummary(), activity.getContent(), activity.getInheritorId(), inheritorName,
                activity.getProjectId(), projectName, activity.getLocationName(), activity.getAddress(),
                activity.getLng(), activity.getLat(), activity.getStartTime(), activity.getEndTime(),
                activity.getSignupStart(), activity.getSignupEnd(), activity.getCapacity(),
                activity.getSignupCount(), remaining, activity.getFee(), activity.getContact(),
                activity.getAuditStatus(), activity.getReviewComment(), activity.getReviewedAt(),
                state, state.label(), signupOpen, mySignup, activity.getCreatedAt());
    }
}
