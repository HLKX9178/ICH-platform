package com.example.heritage.heritage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 时间轴节点入参。
 *
 * <p>坐标可空：不填表示该节点就在项目的起源地，前端回落到 `originLng/originLat`，
 * 避免录入者为了"填满表单"把同一个坐标抄三遍。</p>
 */
@Schema(description = "时间轴节点")
public record TimelineEventDTO(

        @Schema(description = "年代分组，做时间轴刻度用", example = "宋代")
        @NotBlank(message = "请填写年代")
        @Size(max = 50, message = "年代不能超过 50 个字符")
        String era,

        @Schema(description = "展示用年份文案，允许模糊表述", example = "约 1086 年")
        @Size(max = 30, message = "年份文案不能超过 30 个字符")
        String yearLabel,

        @Schema(description = "节点标题", example = "双面绣雏形出现")
        @NotBlank(message = "请填写节点标题")
        @Size(max = 100, message = "标题不能超过 100 个字符")
        String title,

        @Schema(description = "节点描述", example = "苏州吴县一带出现双面绣……")
        @Size(max = 1000, message = "描述不能超过 1000 个字符")
        String description,

        @Schema(description = "经度，GCJ-02；不填则沿用项目起源地", example = "120.585300")
        @DecimalMin(value = "-180", message = "经度应在 -180 到 180 之间")
        @DecimalMax(value = "180", message = "经度应在 -180 到 180 之间")
        BigDecimal lng,

        @Schema(description = "纬度，GCJ-02；不填则沿用项目起源地", example = "31.298900")
        @DecimalMin(value = "-90", message = "纬度应在 -90 到 90 之间")
        @DecimalMax(value = "90", message = "纬度应在 -90 到 90 之间")
        BigDecimal lat,

        @Schema(description = "节点配图相对路径", example = "/files/demo/timeline-suxiu-1.jpg")
        @Size(max = 255, message = "图片地址过长")
        String imageUrl,

        @Schema(description = "排序值，越小越靠前；不填按提交顺序", example = "0")
        @Min(value = 0, message = "排序值不能为负")
        Integer sortOrder
) {
}
