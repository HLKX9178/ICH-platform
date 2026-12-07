package com.example.heritage.work.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * 作品热点整组保存。
 *
 * <p>坐标用 0–100 的百分比。前端标注工具把点击位置换算成百分比后提交，
 * 后端不做任何图像相关的计算，也不保存原图尺寸——那属于前端渲染细节。</p>
 */
@Schema(description = "作品热点保存")
public record WorkHotspotSaveDTO(

        @Schema(description = "热点列表，传空数组表示清空")
        @Valid
        List<Item> items
) {

    @Schema(description = "单个热点")
    public record Item(

            @Schema(description = "水平位置百分比，0 为左边缘", example = "42.50",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull(message = "热点横坐标不能为空")
            @DecimalMin(value = "0", message = "热点横坐标不能小于 0")
            @DecimalMax(value = "100", message = "热点横坐标不能大于 100")
            BigDecimal xPercent,

            @Schema(description = "垂直位置百分比，0 为上边缘", example = "38.00",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull(message = "热点纵坐标不能为空")
            @DecimalMin(value = "0", message = "热点纵坐标不能小于 0")
            @DecimalMax(value = "100", message = "热点纵坐标不能大于 100")
            BigDecimal yPercent,

            @Schema(description = "热点标题", example = "猫眼·接针",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank(message = "请填写热点标题")
            @Size(max = 50, message = "热点标题最多 50 字")
            String title,

            @Schema(description = "讲解内容", example = "瞳孔用接针层层压色，需在 0.5 毫米内换四种线")
            @Size(max = 500, message = "讲解内容最多 500 字")
            String description,

            @Schema(description = "排序值，不传则按数组下标", example = "0")
            Integer sortOrder
    ) {
    }
}
