package com.example.heritage.common.enums;

/**
 * 发布状态。项目、文章、活动共用一套：三者都是"先写完、再上线、可能主动撤下"的内容。
 *
 * <p>三态而不是布尔 {@code published}：下架（OFFLINE）与从未发布（DRAFT）在运营上是两件事——
 * 前者是"曾经上线、主动撤下"，后者是"还没写完"。混成一个 false 会让后台无法筛选。</p>
 *
 * <p>放在 {@code common} 而不是某个业务模块：account 模块的传承人主页也要按项目发布状态过滤，
 * 若留在 heritage 包里，account 就反向依赖了 heritage。</p>
 */
public enum PublishStatus {
    DRAFT,
    PUBLISHED,
    OFFLINE
}
