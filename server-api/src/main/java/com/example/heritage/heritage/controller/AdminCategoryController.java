package com.example.heritage.heritage.controller;

import com.example.heritage.common.result.Result;
import com.example.heritage.heritage.dto.CategorySaveDTO;
import com.example.heritage.heritage.dto.CategoryStatusDTO;
import com.example.heritage.heritage.service.CategoryService;
import com.example.heritage.heritage.vo.CategoryVO;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台门类管理。
 *
 * <p>门类数量少，列表不分页；排序靠 {@code sortOrder} 而不是创建时间，
 * 因为运营需要手动把"传统技艺"顶到最前面。</p>
 */
@Tag(name = "门类管理")
@RestController
@RequestMapping("/admin/categories")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "门类列表", description = "含已停用门类，按排序值升序")
    @GetMapping
    public Result<List<CategoryVO>> list() {
        return Result.ok(categoryService.list(false));
    }

    @Operation(summary = "新增门类")
    @PostMapping
    public Result<CategoryVO> create(@Valid @RequestBody CategorySaveDTO dto) {
        return Result.ok(categoryService.create(dto));
    }

    @Operation(summary = "修改门类")
    @PostMapping("/{id}")
    public Result<CategoryVO> update(@PathVariable Long id, @Valid @RequestBody CategorySaveDTO dto) {
        return Result.ok(categoryService.update(id, dto));
    }

    @Operation(summary = "启用 / 停用门类", description = "停用后前台筛选不再出现该门类")
    @PostMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @Valid @RequestBody CategoryStatusDTO dto) {
        categoryService.changeStatus(id, dto.status());
        return Result.ok();
    }

    @Operation(summary = "删除门类", description = "门类下还有项目时拒绝删除")
    @PostMapping("/{id}/delete")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }
}
