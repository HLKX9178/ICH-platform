package com.example.heritage.interaction.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.service.BrowseHistoryService;
import com.example.heritage.interaction.vo.BrowseHistoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 浏览记录。
 *
 * <p>记录接口用 POST 且幂等：详情页加载后调一次即可，重复调只刷新时间。
 * 不做成 GET 是因为它有写的副作用，GET 会被浏览器与中间层缓存。</p>
 */
@Tag(name = "浏览记录")
@RestController
@RequestMapping("/api/browse-history")
@RequiredArgsConstructor
public class BrowseHistoryController {

    private final BrowseHistoryService browseHistoryService;

    @Operation(summary = "记录一次浏览", description = "同一对象重复浏览只刷新时间；目标须公开可见")
    @PostMapping
    public Result<BrowseHistoryVO> record(@RequestParam BusinessType businessType,
                                          @RequestParam Long businessId) {
        return Result.ok(browseHistoryService.record(businessType, businessId));
    }

    @Operation(summary = "我的浏览记录分页", description = "按最近浏览时间倒序；可按对象类型筛选")
    @GetMapping
    public Result<PageResult<BrowseHistoryVO>> myHistory(@RequestParam(required = false) BusinessType businessType,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size) {
        return Result.ok(browseHistoryService.myPage(businessType, page, size));
    }

    @Operation(summary = "删除单条浏览记录")
    @PostMapping("/{id}/delete")
    public Result<Void> remove(@PathVariable Long id) {
        browseHistoryService.remove(id);
        return Result.ok();
    }

    @Operation(summary = "清空浏览记录", description = "返回实际删除条数")
    @PostMapping("/clear")
    public Result<Integer> clear() {
        return Result.ok(browseHistoryService.clear());
    }
}
