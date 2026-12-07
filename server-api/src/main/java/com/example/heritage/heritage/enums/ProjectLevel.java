package com.example.heritage.heritage.enums;

import lombok.Getter;

/**
 * 非遗项目级别。
 *
 * <p>把中文标签放在枚举里而不是前端硬编码：级别是固定四级，
 * 但将来若改叫法（如"市级"改"地市级"），只需改这一处。</p>
 */
@Getter
public enum ProjectLevel {

    NATIONAL("国家级"),
    PROVINCIAL("省级"),
    MUNICIPAL("市级"),
    COUNTY("县级");

    private final String label;

    ProjectLevel(String label) {
        this.label = label;
    }
}
