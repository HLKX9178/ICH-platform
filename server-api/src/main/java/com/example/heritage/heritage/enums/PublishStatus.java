package com.example.heritage.heritage.enums;

/**
 * 项目发布状态。
 *
 * <p>三态而不是布尔 {@code published}：下架（OFFLINE）与从未发布（DRAFT）在运营上是两件事——
 * 前者是"曾经上线、主动撤下"，后者是"还没写完"。混成一个 false 会让后台无法筛选。</p>
 */
public enum PublishStatus {
    DRAFT,
    PUBLISHED,
    OFFLINE
}
