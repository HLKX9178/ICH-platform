package com.example.heritage.heritage.dto;

import com.example.heritage.heritage.enums.ProjectLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 新增 / 修改非遗项目。
 *
 * <p>不含 {@code publishStatus}：上下架是独立动作，混进编辑表单会出现
 * "改个错别字顺手把草稿发布出去"的误操作。</p>
 */
@Schema(description = "保存非遗项目")
public record ProjectSaveDTO(

        @Schema(description = "所属门类 ID", example = "1")
        @NotNull(message = "请选择所属门类")
        Long categoryId,

        @Schema(description = "项目名称", example = "苏绣")
        @NotBlank(message = "请填写项目名称")
        @Size(max = 100, message = "名称不能超过 100 个字符")
        String name,

        @Schema(description = "级别", example = "NATIONAL")
        @NotNull(message = "请选择级别")
        ProjectLevel level,

        @Schema(description = "地区编码", example = "320500")
        @Size(max = 20, message = "地区编码不能超过 20 个字符")
        String regionCode,

        @Schema(description = "封面相对路径")
        @Size(max = 255, message = "封面地址过长")
        String cover,

        @Schema(description = "摘要，列表页展示", example = "以针代笔、以线代墨的江南刺绣技艺")
        @Size(max = 500, message = "摘要不能超过 500 字")
        String summary,

        @Schema(description = "正文富文本")
        String content,

        @Schema(description = "起源地经度（GCJ-02）", example = "120.585300")
        @DecimalMin(value = "-180.0", message = "经度超出范围")
        @DecimalMax(value = "180.0", message = "经度超出范围")
        BigDecimal originLng,

        @Schema(description = "起源地纬度（GCJ-02）", example = "31.298900")
        @DecimalMin(value = "-90.0", message = "纬度超出范围")
        @DecimalMax(value = "90.0", message = "纬度超出范围")
        BigDecimal originLat,

        @Schema(description = "起源年代", example = "宋代")
        @Size(max = 50, message = "年代不能超过 50 个字符")
        String originEra
) {
}
