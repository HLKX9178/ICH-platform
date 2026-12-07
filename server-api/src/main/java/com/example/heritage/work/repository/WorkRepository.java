package com.example.heritage.work.repository;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.work.entity.Work;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WorkRepository extends JpaRepository<Work, Long>, JpaSpecificationExecutor<Work> {

    long countByInheritorIdAndAuditStatus(Long inheritorId, AuditStatus auditStatus);

    List<Work> findByInheritorIdAndAuditStatusOrderByIdDesc(Long inheritorId, AuditStatus auditStatus);

    /**
     * 浏览量自增走单条 UPDATE，不读实体再写回。
     *
     * <p>详情页是热点接口，读-改-写会带来无谓的版本冲突与行锁持有时间；
     * 一次原子自增就够了，丢一两个计数对展示没有影响。</p>
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Work w set w.viewCount = w.viewCount + 1 where w.id = :id")
    int increaseViewCount(@Param("id") Long id);

    /**
     * 清除某人名下的代表作标记。
     *
     * <p>"代表作"是给访客看的定位（详情页首屏就展示它），一人多件等于没代表作，
     * 所以保存新代表作前先把旧的清掉，而不是在查询时取最新一件。</p>
     */
    @Modifying
    @Query("update Work w set w.representative = false where w.inheritorId = :inheritorId and w.representative = true")
    int clearRepresentative(@Param("inheritorId") Long inheritorId);
}
