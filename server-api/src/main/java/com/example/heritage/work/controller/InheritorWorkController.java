package com.example.heritage.work.controller;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.work.dto.WorkHotspotSaveDTO;
import com.example.heritage.work.dto.WorkImageSaveDTO;
import com.example.heritage.work.dto.WorkSaveDTO;
import com.example.heritage.work.service.WorkService;
import com.example.heritage.work.vo.WorkDetailVO;
import com.example.heritage.work.vo.WorkHotspotVO;
import com.example.heritage.work.vo.WorkImageVO;
import com.example.heritage.work.vo.WorkListVO;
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
 * 传承人工作台：我的作品。
 *
 * <p>路径里没有作者 ID，作者只能来自登录态——这是归属校验最省事也最可靠的做法，
 * 不存在"传了别人的 ID 而忘记校验"的路径。</p>
 */
@Tag(name = "我的作品")
@RestController
@RequestMapping("/inheritor/works")
@PreAuthorize("hasAnyRole('INHERITOR','ADMIN')")
@RequiredArgsConstructor
public class InheritorWorkController {

    private final WorkService workService;

    @Operation(summary = "我的作品分页", description = "含待审与驳回；可按状态、项目筛选")
    @GetMapping
    public Result<PageResult<WorkListVO>> page(@RequestParam(required = false) AuditStatus auditStatus,
                                               @RequestParam(required = false) Long projectId,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return Result.ok(workService.mine(auditStatus, projectId, page, size));
    }

    @Operation(summary = "我的作品详情", description = "含未通过审核的作品，供作者看驳回原因")
    @GetMapping("/{id}")
    public Result<WorkDetailVO> detail(@PathVariable Long id) {
        return Result.ok(workService.myDetail(id));
    }

    @Operation(summary = "新增作品", description = "初始状态 PENDING，档案未通过审核时不允许发布")
    @PostMapping
    public Result<WorkDetailVO> create(@Valid @RequestBody WorkSaveDTO dto) {
        return Result.ok(workService.create(dto));
    }

    @Operation(summary = "修改作品", description = "修改后状态退回 PENDING，需重新审核")
    @PostMapping("/{id}")
    public Result<WorkDetailVO> update(@PathVariable Long id, @Valid @RequestBody WorkSaveDTO dto) {
        return Result.ok(workService.update(id, dto));
    }

    @Operation(summary = "删除作品", description = "图集与热点由数据库级联清理")
    @PostMapping("/{id}/delete")
    public Result<Void> delete(@PathVariable Long id) {
        workService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "整组保存图集", description = "传空数组表示清空；顺序即展示顺序")
    @PostMapping("/{id}/images/save")
    public Result<List<WorkImageVO>> saveImages(@PathVariable Long id,
                                                @Valid @RequestBody WorkImageSaveDTO dto) {
        return Result.ok(workService.saveImages(id, dto));
    }

    @Operation(summary = "整组保存热点", description = "坐标是相对封面图的百分比（0–100）")
    @PostMapping("/{id}/hotspots/save")
    public Result<List<WorkHotspotVO>> saveHotspots(@PathVariable Long id,
                                                    @Valid @RequestBody WorkHotspotSaveDTO dto) {
        return Result.ok(workService.saveHotspots(id, dto));
    }
}
