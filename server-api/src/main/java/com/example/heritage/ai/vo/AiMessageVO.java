package com.example.heritage.ai.vo;

import com.example.heritage.ai.enums.AiRole;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 会话中的一条消息。
 *
 * <p>{@code sources} 是入库时留下的引用快照，不是实时查询结果 ——
 * 历史回看要看到"当时引用了什么"，而不是"现在能引用什么"。</p>
 */
@Schema(description = "AI 消息")
public record AiMessageVO(

        @Schema(description = "消息 ID", example = "9001")
        Long id,

        @Schema(description = "角色", example = "ASSISTANT")
        AiRole role,

        @Schema(description = "文本内容")
        String content,

        @Schema(description = "图片信息摘要；图片本身未落库")
        List<Map<String, Object>> images,

        @Schema(description = "引用来源快照")
        List<Map<String, Object>> sources,

        @Schema(description = "创建时间")
        Instant createdAt
) {
}
