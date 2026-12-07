package com.example.heritage.product.dto;

import com.example.heritage.product.enums.ProductCategory;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 商品新增/修改入参。
 *
 * <p>价格同时限制位数与小数位：{@code numeric(10,2)} 最多 8 位整数 + 2 位小数，
 * 前端传 123456789.999 会被数据库拒绝，不如在这里给出可读的提示。</p>
 */
@Schema(description = "商品保存")
public record ProductSaveDTO(

        @Schema(description = "所属非遗项目 ID，可为空", example = "1")
        Long projectId,

        @Schema(description = "商品名称", example = "苏绣·缠枝莲团扇", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请填写商品名称")
        @Size(max = 100, message = "商品名称最多 100 字")
        String name,

        @Schema(description = "分类", example = "CRAFT")
        ProductCategory category,

        @Schema(description = "封面图地址")
        @Size(max = 255, message = "封面地址最多 255 字符")
        String cover,

        @Schema(description = "一句话卖点")
        @Size(max = 500, message = "卖点最多 500 字")
        String summary,

        @Schema(description = "富文本详情")
        @Size(max = 20000, message = "详情最多 20000 字")
        String description,

        @Schema(description = "工艺说明")
        @Size(max = 1000, message = "工艺说明最多 1000 字")
        String craft,

        @Schema(description = "文化寓意")
        @Size(max = 1000, message = "文化寓意最多 1000 字")
        String meaning,

        @Schema(description = "购买须知")
        @Size(max = 1000, message = "购买须知最多 1000 字")
        String notice,

        @Schema(description = "单价（元）", example = "268.00", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请填写价格")
        @DecimalMin(value = "0", message = "价格不能为负")
        @DecimalMax(value = "99999999.99", message = "价格超出上限")
        @Digits(integer = 8, fraction = 2, message = "价格最多两位小数")
        BigDecimal price,

        @Schema(description = "库存", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "请填写库存")
        @Min(value = 0, message = "库存不能为负")
        Integer stock
) {
}
