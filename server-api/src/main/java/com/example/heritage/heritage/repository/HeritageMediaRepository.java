package com.example.heritage.heritage.repository;

import com.example.heritage.heritage.entity.HeritageMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 项目媒体仓储。媒体是"整组替换"语义，删除后重插。
 */
public interface HeritageMediaRepository extends JpaRepository<HeritageMedia, Long> {

    List<HeritageMedia> findByProjectIdOrderBySortOrderAscIdAsc(Long projectId);

    @Modifying
    @Query("delete from HeritageMedia m where m.projectId = :projectId")
    int deleteByProjectId(@Param("projectId") Long projectId);
}
