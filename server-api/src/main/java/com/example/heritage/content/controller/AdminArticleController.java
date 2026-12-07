package com.example.heritage.content.controller;

import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.content.dto.ArticleSaveDTO;
import com.example.heritage.content.dto.ArticleStatusDTO;
import com.example.heritage.content.service.ArticleService;
import com.example.heritage.content.vo.ArticleDetailVO;
import com.example.heritage.content.vo.ArticleListVO;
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
 * 后台资讯管理。
 */
@Tag(name = "资讯管理")
@RestController
@RequestMapping("/admin/articles")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminArticleController {

    private final ArticleService articleService;

    @Operation(summary = "资讯分页列表", description = "含草稿与已下架；支持状态与标题关键字筛选")
    @GetMapping
    public Result<PageResult<ArticleListVO>> page(@RequestParam(required = false) PublishStatus status,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(articleService.adminPage(status, keyword, page, size));
    }

    @Operation(summary = "资讯详情（编辑用）")
    @GetMapping("/{id}")
    public Result<ArticleDetailVO> detail(@PathVariable Long id) {
        return Result.ok(articleService.adminDetail(id));
    }

    @Operation(summary = "新增资讯", description = "初始为草稿，不进入前台")
    @PostMapping
    public Result<ArticleDetailVO> create(@Valid @RequestBody ArticleSaveDTO dto) {
        return Result.ok(articleService.create(dto));
    }

    @Operation(summary = "修改资讯")
    @PostMapping("/{id}")
    public Result<ArticleDetailVO> update(@PathVariable Long id, @Valid @RequestBody ArticleSaveDTO dto) {
        return Result.ok(articleService.update(id, dto));
    }

    @Operation(summary = "发布 / 下架", description = "发布前必须有正文")
    @PostMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @Valid @RequestBody ArticleStatusDTO dto) {
        articleService.changeStatus(id, dto);
        return Result.ok();
    }

    @Operation(summary = "删除资讯")
    @PostMapping("/{id}/delete")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.delete(id);
        return Result.ok();
    }
}
