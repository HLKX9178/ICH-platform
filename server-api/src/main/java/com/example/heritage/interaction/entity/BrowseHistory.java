package com.example.heritage.interaction.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.interaction.enums.BusinessType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 浏览记录。
 *
 * <p>同一账号对同一对象只留一条，重复浏览更新 {@code updatedAt}。
 * 这样记录数上限被"对象总数"锁死，不会像流水日志那样无限增长，
 * 也因此不需要单独的分表或归档策略。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "browse_history")
public class BrowseHistory extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_type", nullable = false, length = 20)
    private BusinessType businessType;

    @Column(name = "business_id", nullable = false)
    private Long businessId;
}
