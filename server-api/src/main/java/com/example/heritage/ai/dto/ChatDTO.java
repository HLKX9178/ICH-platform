package com.example.heritage.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 对话请求。
 *
 * <p>{@code images} 是 base64 data URL：拍完照继续追问时把图片带上。
 * 图片只在本次请求内使用，不落库（base64 存库会让单条消息膨胀到几 MB）。</p>
 */
@Schema(description = "AI 对话请求")
public record ChatDTO(

        @Schema(description = "会话 ID；为空则新建会话", example = "12")
        Long sessionId,

        @Schema(description = "用户问题", example = "苏绣的双面绣是怎么做到的？",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请输入问题")
        @Size(max = 2000, message = "问题最多 2000 字")
        String question,

        @Schema(description = "图片 data URL 列表，最多 3 张；仅本次请求使用")
        @Size(max = 3, message = "最多带 3 张图片")
        List<String> images
) {
}
