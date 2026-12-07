package com.example.heritage.common.enums;

/**
 * 审核状态。传承人、作品、商品、活动、资讯共用同一套语义。
 *
 * <p>迁移状态只能用 {@code AuditStatusMachine} 之类的方法显式流转，
 * 禁止业务代码直接 setStatus 跳过校验。</p>
 *
 * <p>可逆性差异：PENDING → PASSED/REJECTED 单向；REJECTED 允许改后重新提交回 PENDING。</p>
 */
public enum AuditStatus {
    PENDING,
    PASSED,
    REJECTED
}
