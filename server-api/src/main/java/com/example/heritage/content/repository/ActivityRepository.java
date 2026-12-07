package com.example.heritage.content.repository;

import com.example.heritage.content.entity.Activity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivityRepository extends JpaRepository<Activity, Long>, JpaSpecificationExecutor<Activity> {

    /**
     * 占用一个名额。
     *
     * <p>把"余量判断"和"人数自增"合成一条语句，是防超员的关键：
     * 先 count 再 +1 在并发下会被插队，两个请求都判定"还剩 1 个"，
     * 结果超员。影响行数为 0 就代表名额已满。</p>
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Activity a set a.signupCount = a.signupCount + 1 "
            + "where a.id = :id and a.signupCount < a.capacity")
    int occupySeat(@Param("id") Long id);

    /**
     * 释放一个名额。条件 {@code signupCount > 0} 防止并发取消把人数减成负数。
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Activity a set a.signupCount = a.signupCount - 1 "
            + "where a.id = :id and a.signupCount > 0")
    int releaseSeat(@Param("id") Long id);
}
