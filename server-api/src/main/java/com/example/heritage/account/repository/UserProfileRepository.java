package com.example.heritage.account.repository;

import com.example.heritage.account.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 普通用户资料仓储。
 *
 * <p>{@code findByAccountIdIn} 专为列表页批量补资料准备：
 * 先分页查账号，再用一次 IN 查询取昵称，避免 N+1。</p>
 */
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    Optional<UserProfile> findByAccountId(Long accountId);

    List<UserProfile> findByAccountIdIn(Collection<Long> accountIds);
}
