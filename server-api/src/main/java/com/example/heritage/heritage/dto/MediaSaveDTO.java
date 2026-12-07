package com.example.heritage.heritage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 整组保存项目媒体。
 *
 * <p>用对象包一层而不是直接收数组：将来要在同一请求里加"是否清空旧文件"这类开关时，
 * 不会破坏请求体结构。</p>
 */
@Schema(description = "整组保存项目媒体")
public record MediaSaveDTO(

        @Schema(description = "媒体列表，传空数组表示清空")
        @Valid
        List<MediaItemDTO> items
) {
}
