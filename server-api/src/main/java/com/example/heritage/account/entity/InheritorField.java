package com.example.heritage.account.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 传承人领域标签（多值）。
 *
 * <p>存字典码而不是中文：标签将来可能要改文案、做多语言，
 * 存中文会让"改个叫法"变成全表更新。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "inheritor_field")
public class InheritorField extends BaseEntity {

    @Column(nullable = false)
    private Long inheritorId;

    @Column(nullable = false, length = 30)
    private String fieldCode;
}
