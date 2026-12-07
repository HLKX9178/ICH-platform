package com.example.heritage.interaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * 关注传承人。
 */
@Schema(description = "关注传承人")
public record FollowDTO(

        @Schema(description = "传承人档案 ID（不是账号 ID）", example = "1",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择要关注的传承人")
        @Positive(message = "传承人 ID 必须为正数")
        Long inheritorId
) {
}
