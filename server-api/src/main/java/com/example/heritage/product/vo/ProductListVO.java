package com.example.heritage.product.vo;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.product.entity.Product;
import com.example.heritage.product.enums.ProductCategory;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 商品列表项，前台/工作台/后台共用。
 *
 * <p>带 {@code categoryLabel} 与 {@code auditStatus}：前台当筛选与展示用，
 * 后台当状态标识用，省掉前端维护一份枚举中文映射。</p>
 */
@Schema(description = "商品列表项")
public record ProductListVO(

        @Schema(description = "商品 ID", example = "1")
        Long id,

        @Schema(description = "名称", example = "苏绣·缠枝莲团扇")
        String name,

        @Schema(description = "封面")
        String cover,

        @Schema(description = "卖点")
        String summary,

        @Schema(description = "单价", example = "268.00")
        BigDecimal price,

        @Schema(description = "库存", example = "12")
        Integer stock,

        @Schema(description = "销量", example = "3")
        Integer sales,

        @Schema(description = "分类", example = "CRAFT")
        ProductCategory category,

        @Schema(description = "分类中文", example = "手工艺品")
        String categoryLabel,

        @Schema(description = "所属项目 ID", example = "1")
        Long projectId,

        @Schema(description = "所属项目名称", example = "苏绣")
        String projectName,

        @Schema(description = "作者档案 ID", example = "1")
        Long inheritorId,

        @Schema(description = "作者姓名", example = "陈守拙")
        String inheritorName,

        @Schema(description = "审核状态", example = "PASSED")
        AuditStatus auditStatus,

        @Schema(description = "是否上架", example = "true")
        Boolean onShelf,

        @Schema(description = "创建时间", example = "2026-12-07T18:40:00+08:00")
        Instant createdAt
) {

    public static ProductListVO of(Product product, String projectName, String inheritorName) {
        return new ProductListVO(product.getId(), product.getName(), product.getCover(),
                product.getSummary(), product.getPrice(), product.getStock(), product.getSales(),
                product.getCategory(),
                product.getCategory() == null ? null : product.getCategory().getLabel(),
                product.getProjectId(), projectName, product.getInheritorId(), inheritorName,
                product.getAuditStatus(), product.getOnShelf(), product.getCreatedAt());
    }
}
