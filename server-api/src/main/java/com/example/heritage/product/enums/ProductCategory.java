package com.example.heritage.product.enums;

import lombok.Getter;

/**
 * 商品分类。
 *
 * <p>用枚举而不是自由文本：分类是前台筛选维度，自由文本会出现
 * "文房""文房用品""stationery"三种写法，筛选必然漏。</p>
 */
@Getter
public enum ProductCategory {

    CRAFT("手工艺品"),
    STATIONERY("文房雅玩"),
    ACCESSORY("配饰"),
    CLOTHING("服饰"),
    FOOD("食品"),
    OTHER("其他");

    private final String label;

    ProductCategory(String label) {
        this.label = label;
    }
}
