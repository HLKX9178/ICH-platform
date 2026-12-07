package com.example.heritage.lineage.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 师承关系：一条记录表示"某位师父收了某位徒弟"。
 *
 * <p>多师多徒是常态，所以既不限制一个人只能有一个师父，也不限制只能有一个徒弟。
 * 数据库用 {@code (master_id, apprentice_id)} 唯一约束防止同一对关系重复登记，
 * 但"环"（A→B→C→A）无法用约束表达，必须由应用层在写入前用递归查询判定。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "lineage_relation")
public class LineageRelation extends BaseEntity {

    @Column(name = "master_id", nullable = false)
    private Long masterId;

    @Column(name = "apprentice_id", nullable = false)
    private Long apprenticeId;

    private Integer startYear;

    @Column(length = 500)
    private String relationNote;
}
