package com.example.heritage.heritage.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.common.enums.EnableStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 非遗门类。
 *
 * <p>停用不等于删除：历史项目仍指向它，删了会留下悬空引用；
 * 停用只让前台不再出现在筛选里。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "heritage_category")
public class HeritageCategory extends BaseEntity {

    @Column(nullable = false, length = 50)
    private String name;

    @Column(length = 255)
    private String icon;

    @Column(nullable = false)
    private Integer sortOrder = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EnableStatus status = EnableStatus.ENABLED;

    @Column(length = 500)
    private String description;
}
