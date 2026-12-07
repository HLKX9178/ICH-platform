package com.example.heritage.interaction.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 关注传承人。
 *
 * <p>与收藏分开建表：关注只有一个业务对象，可以上真外键，
 * 传承人档案被删时关注关系跟着消失，不会留下指向空档案的粉丝数。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "follow")
public class Follow extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "inheritor_id", nullable = false)
    private Long inheritorId;
}
