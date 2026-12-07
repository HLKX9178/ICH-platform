package com.example.heritage.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 活动新增 / 修改。
 *
 * <p>时间用 {@link Instant}：活动时间是"时刻"，跨时区不能丢偏移量。
 * 前端按 ISO-8601 带偏移量提交（如 {@code 2026-12-20T09:00:00+08:00}），
 * 与接口出参格式一致，不必记两套格式。</p>
 */
@Schema(description = "活动保存")
public record ActivitySaveDTO(

        @Schema(description = "关联非遗项目 ID，可为空")
        Long projectId,

        @Schema(description = "活动标题", example = "苏绣双面绣体验课 · 平江路",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请填写活动标题")
        @Size(max = 150, message = "标题最多 150 字")
        String title,

        @Schema(description = "封面图地址")
        @Size(max = 255, message = "封面地址最多 255 字符")
        String cover,

        @Schema(description = "一句话简介")
        @Size(max = 500, message = "简介最多 500 字")
        String summary,

        @Schema(description = "富文本详情")
        @Size(max = 20000, message = "详情最多 20000 字")
        String content,

        @Schema(description = "场地名称", example = "平江路非遗工坊")
        @Size(max = 150, message = "场地名称最多 150 字")
        String locationName,

        @Schema(description = "详细地址")
        @Size(max = 255, message = "地址最多 255 字符")
        String address,

        @Schema(description = "经度（GCJ-02）", example = "120.632")
        @DecimalMin(value = "-180", message = "经度超出范围")
        @DecimalMax(value = "180", message = "经度超出范围")
        BigDecimal lng,

        @Schema(description = "纬度（GCJ-02）", example = "31.317")
        @DecimalMin(value = "-90", message = "纬度超出范围")
        @DecimalMax(value = "90", message = "纬度超出范围")
        BigDecimal lat,

        @Schema(description = "活动开始时间", example = "2026-12-17T09:00:00+08:00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择活动开始时间")
        Instant startTime,

        @Schema(description = "活动结束时间", example = "2026-12-17T12:00:00+08:00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择活动结束时间")
        Instant endTime,

        @Schema(description = "报名开始时间", example = "2026-12-06T00:00:00+08:00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择报名开始时间")
        Instant signupStart,

        @Schema(description = "报名截止时间", example = "2026-12-14T00:00:00+08:00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择报名截止时间")
        Instant signupEnd,

        @Schema(description = "名额上限", example = "20", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请填写名额上限")
        @Min(value = 1, message = "名额至少为 1")
        Integer capacity,

        @Schema(description = "费用（元），0 表示免费", example = "128.00")
        @DecimalMin(value = "0", message = "费用不能为负")
        @Digits(integer = 8, fraction = 2, message = "费用最多两位小数")
        BigDecimal fee,

        @Schema(description = "咨询电话", example = "0512-88886666")
        @Size(max = 50, message = "联系方式最多 50 字")
        String contact
) {
}
