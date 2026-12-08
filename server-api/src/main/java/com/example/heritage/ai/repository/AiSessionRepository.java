package com.example.heritage.ai.repository;

import com.example.heritage.ai.entity.AiSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiSessionRepository extends JpaRepository<AiSession, Long> {

    Page<AiSession> findByAccountIdOrderByLastMessageAtDesc(Long accountId, Pageable pageable);

    /** 后台看全部会话：不按账号过滤 */
    Page<AiSession> findAllByOrderByLastMessageAtDesc(Pageable pageable);

    /** 取会话时带归属：查别人会话与查不存在返回同一个 404，不暴露"这个 ID 存在" */
    Optional<AiSession> findByIdAndAccountId(Long id, Long accountId);
}
