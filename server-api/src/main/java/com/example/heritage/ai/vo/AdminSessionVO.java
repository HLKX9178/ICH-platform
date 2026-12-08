package com.example.heritage.ai.vo;

import com.example.heritage.ai.entity.AiSession;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 后台会话视图：比用户侧多一个 {@code accountId} 与消息条数。
 *
 * <p>排查"AI 答歪了"时，管理员需要知道这个会话是谁的、聊了多少轮，
 * 这两项在用户侧 {@link AiSessionVO} 里刻意不暴露。</p>
 */
@Schema(description = "后台会话")
public record AdminSessionVO(

        @Schema(description = "会话 ID", example = "11") Long id,

        @Schema(description = "所属账号；游客会话为空", example = "5") Long accountId,

        @Schema(description = "标题，取首条提问前 30 字", example = "苏绣的工艺特点是什么？") String title,

        @Schema(description = "消息条数", example = "2") long messageCount,

        @Schema(description = "最后一条消息时间") Instant lastMessageAt,

        @Schema(description = "创建时间") Instant createdAt
) {

    public static AdminSessionVO of(AiSession session, long messageCount) {
        return new AdminSessionVO(session.getId(), session.getAccountId(), session.getTitle(),
                messageCount, session.getLastMessageAt(), session.getCreatedAt());
    }
}
