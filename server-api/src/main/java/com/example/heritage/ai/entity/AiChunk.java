package com.example.heritage.ai.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.common.enums.BusinessType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 知识切片。
 *
 * <p>注意：{@code embedding} 与 {@code metadata} 两列<b>没有映射</b>。
 * 向量列的读写都走 native SQL（写入要 {@code cast(? as vector)}，检索要 {@code <=>}），
 * 映射成 {@code float[]} 再配 AttributeConverter 只会把简单事做复杂，
 * 而且 Hibernate 的类型校验也帮不上忙。读取路径只取文本字段，够用。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "ai_chunk")
public class AiChunk extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private BusinessType sourceType;

    @Column(name = "source_id", nullable = false)
    private Long sourceId;

    @Column(name = "chunk_index", nullable = false)
    private Integer chunkIndex;

    @Column(length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;
}
