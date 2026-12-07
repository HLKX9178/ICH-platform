package com.example.heritage.product.controller;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.product.dto.ProductAuditDTO;
import com.example.heritage.product.service.ProductService;
import com.example.heritage.product.vo.ProductDetailVO;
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

/**
 * 后台商品审核。
 *
 * <p>审核通过不等于上架：通过只是"允许卖"，上架仍是传承人的动作。
 * 这条分工要在审核页的文案里讲清楚，否则管理员会以为审完就该出现在前台。</p>
 */
@Tag(name = "商品审核")
@RestController
@RequestMapping("/admin/products")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;

    @Operation(summary = "商品审核队列", description = "可按状态与名称关键字筛选；不传状态即全部")
    @GetMapping
    public Result<PageResult<ProductListVO>> page(@RequestParam(required = false) AuditStatus auditStatus,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(productService.adminPage(auditStatus, keyword, page, size));
    }

    @Operation(summary = "商品详情（审核用）", description = "含图集、工艺、寓意，便于判断与描述是否相符")
    @GetMapping("/{id}")
    public Result<ProductDetailVO> detail(@PathVariable Long id) {
        return Result.ok(productService.adminDetail(id));
    }

    @Operation(summary = "审核商品", description = "通过或驳回；驳回必须填写意见，且会自动下架")
    @PostMapping("/{id}/audit")
    public Result<ProductDetailVO> audit(@PathVariable Long id, @Valid @RequestBody ProductAuditDTO dto) {
        return Result.ok(productService.audit(id, dto));
    }
}
