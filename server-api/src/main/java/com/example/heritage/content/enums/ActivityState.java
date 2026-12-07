package com.example.heritage.content.enums;

import java.time.Instant;

/**
 * 活动所处阶段。不入库，由时间窗实时算出来。
 *
 * <p>不存字段的原因：这个值随时间自己会变，存下来就必须有定时任务去改，
 * 一旦任务停摆，前台就把"已结束"标成"报名中"。</p>
 */
public enum ActivityState {
    UPCOMING("即将开始"),
    ONGOING("进行中"),
    ENDED("已结束");

    private final String label;

    ActivityState(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /**
     * 按当前时刻判断阶段。
     *
     * <p>边界取闭区间：正好等于开始时间算"进行中"，正好等于结束时间也算，
     * 因为签到动作发生在活动当天，提前一分钟到场不该被拒。</p>
     */
    public static ActivityState of(Instant now, Instant startTime, Instant endTime) {
        if (now.isBefore(startTime)) {
            return UPCOMING;
        }
        if (now.isAfter(endTime)) {
            return ENDED;
        }
        return ONGOING;
    }
}
