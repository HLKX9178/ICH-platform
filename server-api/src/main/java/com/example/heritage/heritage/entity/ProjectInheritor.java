package com.example.heritage.heritage.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 项目 ↔ 传承人关联。
 *
 * <p>{@code inheritorId} 指向 {@code inheritor_profile.id}，不是账号 ID：
 * 同一个账号只有一份档案，但档案的 ID 与账号 ID 是两套自增序列，混用必然出错。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "project_inheritor")
public class ProjectInheritor extends BaseEntity {

    @Column(nullable = false)
    private Long projectId;

    @Column(nullable = false)
    private Long inheritorId;

    @Column(nullable = false)
    private Integer sortOrder = 0;
}
