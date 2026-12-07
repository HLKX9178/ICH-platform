package com.example.heritage.common.enums;

/**
 * 性别。
 *
 * <p>用 UNKNOWN 而不是 null：前端下拉框有"保密"选项，
 * 存 null 会让"未填写"和"选了保密"混在一起。</p>
 */
public enum Gender {
    MALE,
    FEMALE,
    UNKNOWN
}
