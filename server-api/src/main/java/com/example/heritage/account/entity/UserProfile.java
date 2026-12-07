package com.example.heritage.account.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.common.enums.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 普通用户资料，与 {@link Account} 一对一（{@code account_id} 唯一）。
 *
 * <p>只存 ID 不建 {@code @OneToOne} 关联：这一侧永远由 accountId 反查，
 * 建双向关联只会引入懒加载陷阱。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "user_profile")
public class UserProfile extends BaseEntity {

    @Column(nullable = false)
    private Long accountId;

    @Column(length = 50)
    private String nickname;

    @Column(length = 255)
    private String avatar;

    @Column(length = 20)
    private String phone;

    @Column(length = 100)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    @Column(length = 20)
    private String regionCode;
}
