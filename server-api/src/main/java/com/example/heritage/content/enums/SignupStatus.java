package com.example.heritage.content.enums;

/**
 * 报名状态。
 *
 * <p>取消不删记录，只改状态：名单要能追溯"谁报过又退了"，
 * 而且同一个活动重新报名时是复用这条记录，不会在名单里出现两条同人记录。</p>
 */
public enum SignupStatus {
    SIGNED_UP("已报名"),
    CANCELLED("已取消"),
    CHECKED_IN("已签到");

    private final String label;

    SignupStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
