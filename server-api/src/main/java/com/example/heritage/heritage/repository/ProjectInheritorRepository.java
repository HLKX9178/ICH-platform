package com.example.heritage.heritage.repository;

import com.example.heritage.heritage.entity.ProjectInheritor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 项目-传承人关联仓储。
 */
public interface ProjectInheritorRepository extends JpaRepository<ProjectInheritor, Long> {

    List<ProjectInheritor> findByProjectIdOrderBySortOrderAscIdAsc(Long projectId);

    List<ProjectInheritor> findByInheritorId(Long inheritorId);

    @Modifying
    @Query("delete from ProjectInheritor pi where pi.projectId = :projectId")
    int deleteByProjectId(@Param("projectId") Long projectId);
}
