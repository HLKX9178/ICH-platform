package com.example.heritage.work.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.work.service.WorkService;
import com.example.heritage.work.vo.WorkDetailVO;
import com.example.heritage.work.vo.WorkListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台作品接口，游客可访问。
 *
 * <p>筛选只给两个维度：按传承人、按项目。作品本身不做全文检索——
 * 前台已经有项目与传承人两条入口，给作品再加一个搜索框只会分散流量。</p>
 */
@Tag(name = "作品（公开）")
@RestController
@RequestMapping("/public/works")
@RequiredArgsConstructor
public class PublicWorkController {

    private final WorkService workService;

    @Operation(summary = "作品分页列表", description = "只返回已通过审核的作品；代表作排前")
    @GetMapping
    public Result<PageResult<WorkListVO>> page(@RequestParam(required = false) Long projectId,
                                               @RequestParam(required = false) Long inheritorId,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return Result.ok(workService.publicPage(projectId, inheritorId, page, size));
    }

    @Operation(summary = "作品详情", description = "含图集与热点；累加浏览量，未通过审核返回 404")
    @GetMapping("/{id}")
    public Result<WorkDetailVO> detail(@PathVariable Long id) {
        return Result.ok(workService.publicDetail(id));
    }
}
