package com.example.heritage.heritage.repository;

import com.example.heritage.heritage.entity.ProjectTimelineEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 项目时间轴仓储。
 *
 * <p>与媒体一样是"整组替换"语义：保存时先删后插，不逐条比对。
 * 时间轴节点少（个位数），逐条 diff 的复杂度反而更高。</p>
 */
public interface ProjectTimelineRepository extends JpaRepository<ProjectTimelineEvent, Long> {

    List<ProjectTimelineEvent> findByProjectIdOrderBySortOrderAscIdAsc(Long projectId);

    @Modifying
    @Query("delete from ProjectTimelineEvent e where e.projectId = :projectId")
    int deleteByProjectId(@Param("projectId") Long projectId);
}
