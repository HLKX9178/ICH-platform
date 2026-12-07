package com.example.heritage.interaction.dto;

import com.example.heritage.interaction.enums.BusinessType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 发表评论。
 *
 * <p>没有 {@code parentId} 字段，这是有意的：本期只做一级评论，
 * 入参里不出现父评论 ID，前端就不可能误传；以后放开二级时再加。</p>
 */
@Schema(description = "发表评论")
public record CommentDTO(

        @Schema(description = "评论对象类型，商品不支持", example = "PROJECT",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择评论对象类型")
        BusinessType businessType,

        @Schema(description = "评论对象 ID", example = "1",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择评论对象")
        @Positive(message = "对象 ID 必须为正数")
        Long businessId,

        @Schema(description = "评论内容", example = "双面绣的针脚真的看不到，现场看更震撼",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "评论内容不能为空")
        @Size(max = 500, message = "评论最多 500 字")
        String content
) {
}
