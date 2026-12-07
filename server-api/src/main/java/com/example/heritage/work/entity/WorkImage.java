package com.example.heritage.work.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 作品图集的一张图。
 *
 * <p>没有用 JSONB 存整组：图集要按顺序渲染、还要支持"每张图单独备注"，
 * 拆成表后排序与增删都是普通 SQL，也不必为了一个字段引入 JSON 映射依赖。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "work_image")
public class WorkImage extends BaseEntity {

    @Column(name = "work_id", nullable = false)
    private Long workId;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(length = 100)
    private String caption;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
}
