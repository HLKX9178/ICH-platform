package com.example.heritage.content.repository;

import com.example.heritage.content.entity.ActivitySignup;
import com.example.heritage.content.enums.SignupStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ActivitySignupRepository extends JpaRepository<ActivitySignup, Long> {

    Optional<ActivitySignup> findByActivityIdAndAccountId(Long activityId, Long accountId);

    Page<ActivitySignup> findByAccountIdOrderByIdDesc(Long accountId, Pageable pageable);

    Page<ActivitySignup> findByAccountIdAndStatusOrderByIdDesc(Long accountId, SignupStatus status,
                                                              Pageable pageable);

    Page<ActivitySignup> findByActivityIdOrderByIdAsc(Long activityId, Pageable pageable);

    Page<ActivitySignup> findByActivityIdAndStatusOrderByIdAsc(Long activityId, SignupStatus status,
                                                               Pageable pageable);

    /** 名单导出与签到用：只要"已报名"和"已签到"，不含已取消 */
    List<ActivitySignup> findByActivityIdAndStatusInOrderByIdAsc(Long activityId, Collection<SignupStatus> statuses);

    long countByActivityIdAndStatusIn(Long activityId, Collection<SignupStatus> statuses);

    boolean existsBySignupNo(String signupNo);
}
