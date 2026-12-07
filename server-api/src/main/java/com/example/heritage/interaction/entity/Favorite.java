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
 * 收藏。
 *
 * <p>{@code businessId} 指向六张不同的业务表，所以库里没有外键，只有组合唯一键。
 * 目标被删除后收藏记录会留下 —— 列表里靠"目标不存在"把标题显示成"内容已下架"，
 * 而不是让收藏数悄悄变少。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "favorite")
public class Favorite extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_type", nullable = false, length = 20)
    private BusinessType businessType;

    @Column(name = "business_id", nullable = false)
    private Long businessId;
}
