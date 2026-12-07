package com.example.heritage.order.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 收货地址。
 *
 * <p>默认地址的唯一性由数据库部分唯一索引保证（`where is_default`），
 * 应用层"先清后设"只是为了让提示更友好，不是唯一防线。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "address")
public class Address extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "receiver_name", nullable = false, length = 50)
    private String receiverName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(name = "region_code", length = 20)
    private String regionCode;

    @Column(name = "region_text", nullable = false, length = 100)
    private String regionText;

    @Column(nullable = false, length = 200)
    private String detail;

    @Column(name = "is_default", nullable = false)
    private Boolean isDefault = Boolean.FALSE;
}
