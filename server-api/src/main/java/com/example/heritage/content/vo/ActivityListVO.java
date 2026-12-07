package com.example.heritage.content.vo;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.content.entity.Activity;
import com.example.heritage.content.enums.ActivityState;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 活动列表项。
 *
 * <p>{@code remaining} 与 {@code signupOpen} 由后端算好：
 * 前端自己用"名额 - 已报名"和当前时间去判断，时钟一偏就会显示"还能报名"却报不上，
 * 这类错误在演示现场最难解释。</p>
 */
@Schema(description = "活动列表项")
public record ActivityListVO(

        @Schema(description = "活动 ID", example = "1")
        Long id,

        @Schema(description = "标题")
        String title,

        @Schema(description = "封面图")
        String cover,

        @Schema(description = "简介")
        String summary,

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

        @Schema(description = "审核状态", example = "PASSED")
        AuditStatus auditStatus,

        @Schema(description = "所处阶段", example = "UPCOMING")
        ActivityState state,

        @Schema(description = "阶段中文", example = "即将开始")
        String stateLabel,

        @Schema(description = "当前是否可报名", example = "true")
        Boolean signupOpen
) {

    public static ActivityListVO of(Activity activity, String projectName, String inheritorName,
                                    Instant now, boolean signupOpen) {
        ActivityState state = ActivityState.of(now, activity.getStartTime(), activity.getEndTime());
        int remaining = Math.max(0, activity.getCapacity() - activity.getSignupCount());
        return new ActivityListVO(activity.getId(), activity.getTitle(), activity.getCover(),
                activity.getSummary(), activity.getInheritorId(), inheritorName,
                activity.getProjectId(), projectName, activity.getLocationName(),
                activity.getStartTime(), activity.getEndTime(),
                activity.getSignupStart(), activity.getSignupEnd(),
                activity.getCapacity(), activity.getSignupCount(), remaining, activity.getFee(),
                activity.getAuditStatus(), state, state.label(), signupOpen);
    }
}
