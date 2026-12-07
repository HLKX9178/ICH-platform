package com.example.heritage.lineage.repository;

import com.example.heritage.lineage.entity.LineageRelation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * 师承关系仓储。
 *
 * <p>两条递归 CTE 是本模块的核心，都放在 SQL 里而不是 Java 循环：</p>
 * <ul>
 *   <li>{@link #findRelatedNodeIds} —— 从中心节点向"上"（师父）和向"下"（徒弟）
 *       各展开 {@code depth} 层，一次查询拿到星图全部节点；</li>
 *   <li>{@link #wouldCreateCycle} —— 判断拟新增的师徒关系是否成环。</li>
 * </ul>
 *
 * <p>递归用 {@code union} 而不是 {@code union all}：重复行会被去掉，
 * 即便历史数据里已经存在环也不会无限递归（并有 {@code depth} 上限兜底）。</p>
 */
public interface LineageRelationRepository
        extends JpaRepository<LineageRelation, Long>, JpaSpecificationExecutor<LineageRelation> {

    List<LineageRelation> findByMasterIdIn(Collection<Long> masterIds);

    List<LineageRelation> findByApprenticeIdIn(Collection<Long> apprenticeIds);

    List<LineageRelation> findByMasterId(Long masterId);

    boolean existsByMasterIdAndApprenticeId(Long masterId, Long apprenticeId);

    /**
     * 取节点集合内部的全部关系，用于画星图连线。
     *
     * <p>两端都必须落在集合内：否则会把连线画到图外，前端拿到指向不存在节点的边，
     * 要么报错要么静默丢边，排查起来很费时间。</p>
     */
    @Query("select l from LineageRelation l where l.masterId in :ids and l.apprenticeId in :ids")
    List<LineageRelation> findWithin(@Param("ids") Collection<Long> ids);

    /**
     * 从中心节点双向展开，返回深度 {@code depth} 以内的全部节点 ID（含中心自身）。
     *
     * <p>向上与向下分开写：一条递归同时走两个方向会混淆"层级"，
     * 而星图只需要节点集合，两段 {@code union} 合并即可。</p>
     */
    @Query(value = """
            with recursive up as (
                select l.master_id as id, 1 as depth
                from lineage_relation l
                where l.apprentice_id = :centerId
                union
                select l.master_id, u.depth + 1
                from lineage_relation l
                         join up u on l.apprentice_id = u.id
                where u.depth < :depth
            ),
            down as (
                select l.apprentice_id as id, 1 as depth
                from lineage_relation l
                where l.master_id = :centerId
                union
                select l.apprentice_id, d.depth + 1
                from lineage_relation l
                         join down d on l.master_id = d.id
                where d.depth < :depth
            )
            select id from up
            union
            select id from down
            union
            select cast(:centerId as bigint)
            """, nativeQuery = true)
    List<Long> findRelatedNodeIds(@Param("centerId") Long centerId, @Param("depth") int depth);

    /**
     * 成环判定：若"徒弟"已经是"师父"的祖先，则新增 师父→徒弟 会闭合成环。
     *
     * <p>例：已有 A→B、B→C，此时再加 C→A 就成环。查 C 的祖先里有 A 吗——
     * 有的，因为 A→B→C。所以拒绝。</p>
     */
    @Query(value = """
            with recursive ancestors as (
                select l.master_id as id
                from lineage_relation l
                where l.apprentice_id = :masterId
                union
                select l.master_id
                from lineage_relation l
                         join ancestors a on l.apprentice_id = a.id
            )
            select count(*) > 0 from ancestors where id = :apprenticeId
            """, nativeQuery = true)
    boolean wouldCreateCycle(@Param("masterId") Long masterId, @Param("apprenticeId") Long apprenticeId);
}
