package com.example.heritage.product.controller;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.product.dto.ProductImageSaveDTO;
import com.example.heritage.product.dto.ProductSaveDTO;
import com.example.heritage.product.dto.ProductShelfDTO;
import com.example.heritage.product.service.ProductService;
import com.example.heritage.product.vo.ProductDetailVO;
import com.example.heritage.product.vo.ProductImageVO;
import com.example.heritage.product.vo.ProductListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 传承人工作台：我的商品。
 *
 * <p>上架是独立接口而不是保存的一部分：保存是"改资料"，上架是"开始卖"，
 * 混在一起会让改个错别字就顺手把商品下架了。</p>
 */
@Tag(name = "我的商品")
@RestController
@RequestMapping("/inheritor/products")
@PreAuthorize("hasAnyRole('INHERITOR','ADMIN')")
@RequiredArgsConstructor
public class InheritorProductController {

    private final ProductService productService;

    @Operation(summary = "我的商品分页", description = "含待审/驳回/已下架；可按状态筛选")
    @GetMapping
    public Result<PageResult<ProductListVO>> page(@RequestParam(required = false) AuditStatus auditStatus,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(productService.mine(auditStatus, page, size));
    }

    @Operation(summary = "我的商品详情")
    @GetMapping("/{id}")
    public Result<ProductDetailVO> detail(@PathVariable Long id) {
        return Result.ok(productService.myDetail(id));
    }

    @Operation(summary = "新增商品", description = "初始状态 PENDING 且未上架；档案未通过审核时不允许新增")
    @PostMapping
    public Result<ProductDetailVO> create(@Valid @RequestBody ProductSaveDTO dto) {
        return Result.ok(productService.create(dto));
    }

    @Operation(summary = "修改商品",
            description = "标题/封面/详情/价格变化时退回 PENDING 并自动下架；仅改库存不触发重审")
    @PostMapping("/{id}")
    public Result<ProductDetailVO> update(@PathVariable Long id, @Valid @RequestBody ProductSaveDTO dto) {
        return Result.ok(productService.update(id, dto));
    }

    @Operation(summary = "删除商品", description = "已有订单记录时不允许删除，请改为下架")
    @PostMapping("/{id}/delete")
    public Result<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "整组保存图集", description = "传空数组表示清空；顺序即展示顺序")
    @PostMapping("/{id}/images/save")
    public Result<List<ProductImageVO>> saveImages(@PathVariable Long id,
                                                   @Valid @RequestBody ProductImageSaveDTO dto) {
        return Result.ok(productService.saveImages(id, dto));
    }

    @Operation(summary = "上架 / 下架", description = "上架要求审核通过；库存为 0 也允许上架（可预售）")
    @PostMapping("/{id}/shelf")
    public Result<Void> shelf(@PathVariable Long id, @Valid @RequestBody ProductShelfDTO dto) {
        productService.shelf(id, dto);
        return Result.ok();
    }
}
