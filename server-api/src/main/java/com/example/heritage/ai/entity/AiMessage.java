package com.example.heritage.ai.entity;

import com.example.heritage.ai.enums.AiRole;
import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * AI 消息。
 *
 * <p>三个 jsonb 字段在实体里都用 {@code String} 承载，由服务层用 Jackson 序列化/反序列化：
 * 它们各自有明确结构（图片引用、引用快照、工具轨迹），但都不需要被查询或索引，
 * 为它们建 record 与 AttributeConverter 只会增加维护面。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "ai_message")
public class AiMessage extends BaseEntity {

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AiRole role;

    @Column(columnDefinition = "text")
    private String content;

    /** 形如 [{url, width, height}]，不存 base64 */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String images;

    /** 形如 [{type, id, title, chunkId, score}] */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String sources;

    /** 形如 [{name, arguments, rows}] */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tool_trace", columnDefinition = "jsonb")
    private String toolTrace;

    @Column(name = "token_count", nullable = false)
    private Integer tokenCount = 0;
}
