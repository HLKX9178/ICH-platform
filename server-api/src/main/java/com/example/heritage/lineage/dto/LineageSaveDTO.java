package com.example.heritage.lineage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 新增师承关系的入参。
 *
 * <p>{@code startYear} 允许为空：民间拜师未必有确切年份，
 * 强迫填写只会让人随便填一个，反而污染数据。</p>
 */
@Schema(description = "新增师承关系")
public record LineageSaveDTO(

        @Schema(description = "师父的传承人档案 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择师父")
        Long masterId,

        @Schema(description = "徒弟的传承人档案 ID", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请选择徒弟")
        Long apprenticeId,

        @Schema(description = "拜师年份", example = "2012")
        @Min(value = 1900, message = "拜师年份不能早于 1900")
        @Max(value = 2100, message = "拜师年份不能晚于 2100")
        Integer startYear,

        @Schema(description = "关系备注", example = "入室弟子")
        @Size(max = 500, message = "关系备注最多 500 字")
        String relationNote
) {
}
