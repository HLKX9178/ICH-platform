package com.example.heritage.ai.repository;

import com.example.heritage.ai.entity.AiMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

import java.util.List;

public interface AiMessageRepository extends JpaRepository<AiMessage, Long> {

    List<AiMessage> findBySessionIdOrderByIdAsc(Long sessionId);

    Page<AiMessage> findBySessionIdOrderByIdAsc(Long sessionId, Pageable pageable);

    /**
     * 拼多轮上下文用：取最近 N 条再反转。
     *
     * <p>不一次性查全会话：会话可能几十轮，把全部历史塞进 prompt 既费 token，
     * 也会让模型被早期话题带偏。取最近 8 条（4 轮）是常见做法。</p>
     */
    List<AiMessage> findTop8BySessionIdOrderByIdDesc(Long sessionId);

    /**
     * 后台会话列表里的"消息条数"。
     *
     * <p>按页一次性 group by，不在循环里逐条 count —— 一页 20 条会话就是 20 次查询，
     * 这种 N+1 在本地看不出来，上线就是慢查询。</p>
     */
    @Query("select m.sessionId, count(m) from AiMessage m where m.sessionId in :sessionIds group by m.sessionId")
    List<Object[]> countBySessionIds(@Param("sessionIds") Collection<Long> sessionIds);
}
