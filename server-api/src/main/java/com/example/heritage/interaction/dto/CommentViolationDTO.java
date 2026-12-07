package com.example.heritage.interaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 管理员判定评论是否违规。
 *
 * <p>做成"可反复设置"而不是单向的"判违规"：判错了要能撤销，
 * 否则只能删掉重发，评论 ID 会变，追责链就断了。</p>
 */
@Schema(description = "评论违规判定")
public record CommentViolationDTO(

        @Schema(description = "true 标记违规（前台隐藏），false 撤销标记", example = "true",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择是否违规")
        Boolean violation,

        @Schema(description = "判定说明，标记违规时必填", example = "评论含站外联系方式")
        @Size(max = 200, message = "判定说明不能超过 200 字")
        String reason
) {
}
