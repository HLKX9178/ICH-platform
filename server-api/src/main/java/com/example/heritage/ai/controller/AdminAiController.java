package com.example.heritage.ai.controller;

import com.example.heritage.ai.service.AdminAiService;
import com.example.heritage.ai.vo.AdminSessionVO;
import com.example.heritage.ai.vo.ChunkVO;
import com.example.heritage.common.enums.BusinessType;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 后台 AI 运维：看切片、重建索引、看统计。
 *
 * <p>没有"编辑切片"的接口：切片是正文的派生结果，
 * 手改切片会在下次重建时被覆盖，属于给未来挖坑。</p>
 */
@Tag(name = "后台-AI 运维")
@RestController
@RequestMapping("/admin/ai")
@RequiredArgsConstructor
public class AdminAiController {

    private final AdminAiService adminAiService;

    @Operation(summary = "切片分页", description = "按来源类型筛；不返回向量本身")
    @GetMapping("/chunks")
    public Result<PageResult<ChunkVO>> chunks(@RequestParam(required = false) BusinessType sourceType,
                                              @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adminAiService.chunks(sourceType, page, size));
    }

    @Operation(summary = "会话分页", description = "全部会话，含游客会话；带消息条数")
    @GetMapping("/sessions")
    public Result<PageResult<AdminSessionVO>> sessions(@RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adminAiService.sessions(page, size));
    }

    @Operation(summary = "全量重建索引", description = "逐条重建，单条失败不影响其它来源")
    @PostMapping("/reindex")
    public Result<Map<String, Object>> reindex() {
        return Result.ok(adminAiService.reindexAll());
    }

    @Operation(summary = "单条重建", description = "改了一条内容后只想重建它")
    @PostMapping("/reindex/{sourceType}/{sourceId}")
    public Result<Map<String, Object>> reindexOne(@PathVariable BusinessType sourceType,
                                                  @PathVariable Long sourceId) {
        return Result.ok(adminAiService.reindexOne(sourceType, sourceId));
    }

    @Operation(summary = "知识库统计", description = "各类型切片数与总数")
    @GetMapping("/stats")
    public Result<Map<String, Long>> stats() {
        return Result.ok(adminAiService.stats());
    }
}
