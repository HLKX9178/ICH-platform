package com.example.heritage.ai.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * AI 会话。
 *
 * <p>{@code accountId} 可空：游客也能用「拍图识非遗」，这类会话没有归属，
 * 只在当次请求内可见，不进"我的会话"列表。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "ai_session")
public class AiSession extends BaseEntity {

    @Column(name = "account_id")
    private Long accountId;

    @Column(length = 100)
    private String title;

    @Column(name = "last_message_at", nullable = false)
    private Instant lastMessageAt = Instant.now();
}
