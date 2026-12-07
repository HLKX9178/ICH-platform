package com.example.heritage.content.repository;

import com.example.heritage.content.entity.Article;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArticleRepository extends JpaRepository<Article, Long>, JpaSpecificationExecutor<Article> {

    /**
     * 浏览量原子自增。
     *
     * <p>不读实体再写回：详情页是热点接口，读-改-写会持有行锁，
     * 一次条件 UPDATE 的代价远小于一次实体加载。</p>
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Article a set a.viewCount = a.viewCount + 1 where a.id = :id")
    int increaseViewCount(@Param("id") Long id);
}
