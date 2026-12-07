package com.example.heritage.product.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.product.enums.ProductCategory;
import com.example.heritage.product.service.ProductService;
import com.example.heritage.product.vo.ProductDetailVO;
import com.example.heritage.product.vo.ProductListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台商城接口，游客可访问。
 *
 * <p>只返回"审核通过 + 已上架"的商品：这两个条件由 Service 固定，接口不提供关闭它们的开关。</p>
 */
@Tag(name = "商品（公开）")
@RestController
@RequestMapping("/public/products")
@RequiredArgsConstructor
public class PublicProductController {

    private final ProductService productService;

    @Operation(summary = "商品分页列表",
            description = "sort 支持 NEWEST（默认）/ SALES / PRICE_ASC / PRICE_DESC；非法值按默认处理")
    @GetMapping
    public Result<PageResult<ProductListVO>> page(@RequestParam(required = false) Long projectId,
                                                  @RequestParam(required = false) Long inheritorId,
                                                  @RequestParam(required = false) ProductCategory category,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) String sort,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(productService.publicPage(projectId, inheritorId, category, keyword, sort, page, size));
    }

    @Operation(summary = "商品详情", description = "含图集、工艺说明、文化寓意；未上架或未通过审核返回 404")
    @GetMapping("/{id}")
    public Result<ProductDetailVO> detail(@PathVariable Long id) {
        return Result.ok(productService.publicDetail(id));
    }
}
