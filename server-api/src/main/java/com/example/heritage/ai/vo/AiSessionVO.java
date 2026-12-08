package com.example.heritage.ai.vo;

import com.example.heritage.ai.entity.AiSession;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 会话条目。
 */
@Schema(description = "AI 会话")
public record AiSessionVO(

        @Schema(description = "会话 ID", example = "12")
        Long id,

        @Schema(description = "标题，取首条提问前 30 字", example = "苏绣的双面绣是怎么做到的？")
        String title,

        @Schema(description = "最后一条消息时间")
        Instant lastMessageAt,

        @Schema(description = "创建时间")
        Instant createdAt
) {

    public static AiSessionVO of(AiSession session) {
        return new AiSessionVO(session.getId(), session.getTitle(), session.getLastMessageAt(),
                session.getCreatedAt());
    }
}
