package com.example.heritage.heritage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 整组保存时间轴。
 *
 * <p>传空数组 = 清空该项目的时空卡（前端整块隐藏）。
 * 用对象包一层，和媒体、关联传承人的保存接口保持同一种请求形状。</p>
 */
@Schema(description = "整组保存时间轴")
public record TimelineSaveDTO(

        @Schema(description = "节点列表，传空数组表示清空")
        @Valid
        @Size(max = 30, message = "单次最多保存 30 个节点")
        List<TimelineEventDTO> items
) {
}
