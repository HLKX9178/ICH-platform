package com.example.heritage.ai.vo;

import com.example.heritage.ai.entity.AiChunk;
import com.example.heritage.common.enums.BusinessType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 后台切片条目。
 *
 * <p>不返回向量本身：1024 个浮点数对排查没有帮助，只会让响应变成几百 KB。</p>
 */
@Schema(description = "知识切片")
public record ChunkVO(

        @Schema(description = "切片 ID") Long id,

        @Schema(description = "来源类型", example = "PROJECT")
        BusinessType sourceType,

        @Schema(description = "来源 ID", example = "1")
        Long sourceId,

        @Schema(description = "块序号，从 0 开始", example = "0")
        Integer chunkIndex,

        @Schema(description = "来源标题", example = "苏绣")
        String title,

        @Schema(description = "块内容（已转纯文本）")
        String content,

        @Schema(description = "入库时间")
        Instant createdAt
) {

    public static ChunkVO of(AiChunk chunk) {
        return new ChunkVO(chunk.getId(), chunk.getSourceType(), chunk.getSourceId(),
                chunk.getChunkIndex(), chunk.getTitle(), chunk.getContent(), chunk.getCreatedAt());
    }
}
