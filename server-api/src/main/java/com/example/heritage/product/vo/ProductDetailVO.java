package com.example.heritage.product.vo;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.heritage.vo.InheritorBriefVO;
import com.example.heritage.product.entity.Product;
import com.example.heritage.product.enums.ProductCategory;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 商品详情。
 *
 * <p>比列表多三块内容：图集、工艺/寓意/须知三个富文本、审核意见。
 * 前两块是详情页的主体，第三块只在作者与管理员视角有意义。</p>
 */
@Schema(description = "商品详情")
public record ProductDetailVO(

        @Schema(description = "商品 ID", example = "1")
        Long id,

        @Schema(description = "名称", example = "苏绣·缠枝莲团扇")
        String name,

        @Schema(description = "封面")
        String cover,

        @Schema(description = "卖点")
        String summary,

        @Schema(description = "富文本详情")
        String description,

        @Schema(description = "工艺说明")
        String craft,

        @Schema(description = "文化寓意")
        String meaning,

        @Schema(description = "购买须知")
        String notice,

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

        @Schema(description = "作者")
        InheritorBriefVO inheritor,

        @Schema(description = "图集")
        List<ProductImageVO> images,

        @Schema(description = "审核状态", example = "PASSED")
        AuditStatus auditStatus,

        @Schema(description = "审核意见")
        String reviewComment,

        @Schema(description = "审核时间")
        Instant reviewedAt,

        @Schema(description = "是否上架", example = "true")
        Boolean onShelf,

        @Schema(description = "创建时间", example = "2026-12-07T18:40:00+08:00")
        Instant createdAt,

        @Schema(description = "最后修改时间", example = "2026-12-07T18:40:00+08:00")
        Instant updatedAt
) {

    public static ProductDetailVO of(Product product, String projectName, InheritorBriefVO inheritor,
                                     List<ProductImageVO> images) {
        return new ProductDetailVO(product.getId(), product.getName(), product.getCover(),
                product.getSummary(), product.getDescription(), product.getCraft(), product.getMeaning(),
                product.getNotice(), product.getPrice(), product.getStock(), product.getSales(),
                product.getCategory(),
                product.getCategory() == null ? null : product.getCategory().getLabel(),
                product.getProjectId(), projectName, inheritor, images,
                product.getAuditStatus(), product.getReviewComment(), product.getReviewedAt(),
                product.getOnShelf(), product.getCreatedAt(), product.getUpdatedAt());
    }
}
