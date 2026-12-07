package com.example.heritage.interaction.enums;

/**
 * 互动可作用的对象类型。
 *
 * <p>收藏与浏览记录支持全部六种；评论只支持前五种。商品被排除是有意的：
 * 商城已经把"评价"从需求里去掉，如果评论开放到商品，等于绕个弯把它加回来，
 * 还得连带处理"只有买过才能评"的校验，收益远小于成本。</p>
 */
public enum BusinessType {

    PROJECT("非遗项目", true),
    INHERITOR("传承人", true),
    WORK("作品", true),
    ARTICLE("资讯", true),
    ACTIVITY("活动", true),
    PRODUCT("商品", false);

    private final String label;
    private final boolean commentEnabled;

    BusinessType(String label, boolean commentEnabled) {
        this.label = label;
        this.commentEnabled = commentEnabled;
    }

    public String label() {
        return label;
    }

    public boolean commentEnabled() {
        return commentEnabled;
    }
}
