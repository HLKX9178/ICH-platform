package com.example.heritage.heritage.repository;

import com.example.heritage.heritage.entity.HeritageProject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 项目仓储。
 *
 * <p>浏览量用自增 SQL 而不是"读出来 +1 再存"：后者在并发下会丢计数，
 * 两个人同时打开详情页只会加 1。</p>
 */
public interface HeritageProjectRepository
        extends JpaRepository<HeritageProject, Long>, JpaSpecificationExecutor<HeritageProject> {

    long countByCategoryId(Long categoryId);

    /**
     * 自增浏览量。
     *
     * <p>{@code clearAutomatically}：这条 UPDATE 绕过了持久化上下文，
     * 不清缓存的话紧接着读同一个实体拿到的还是旧值。</p>
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update HeritageProject p set p.viewCount = p.viewCount + 1 where p.id = :id")
    int increaseViewCount(@Param("id") Long id);
}
