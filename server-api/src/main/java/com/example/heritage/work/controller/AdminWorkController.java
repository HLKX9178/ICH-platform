package com.example.heritage.work.controller;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.work.dto.WorkAuditDTO;
import com.example.heritage.work.service.WorkService;
import com.example.heritage.work.vo.WorkDetailVO;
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

/**
 * 后台作品审核。
 *
 * <p>默认按 ID 倒序：最新提交的排最前，管理员打开就是待处理队列。</p>
 */
@Tag(name = "作品审核")
@RestController
@RequestMapping("/admin/works")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminWorkController {

    private final WorkService workService;

    @Operation(summary = "作品审核队列", description = "可按状态与标题关键字筛选；不传状态即全部")
    @GetMapping
    public Result<PageResult<WorkListVO>> page(@RequestParam(required = false) AuditStatus auditStatus,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return Result.ok(workService.adminPage(auditStatus, keyword, page, size));
    }

    @Operation(summary = "作品详情（审核用）", description = "含图集与热点，便于判断图文是否相符")
    @GetMapping("/{id}")
    public Result<WorkDetailVO> detail(@PathVariable Long id) {
        return Result.ok(workService.adminDetail(id));
    }

    @Operation(summary = "审核作品", description = "通过或驳回；驳回必须填写意见")
    @PostMapping("/{id}/audit")
    public Result<WorkDetailVO> audit(@PathVariable Long id, @Valid @RequestBody WorkAuditDTO dto) {
        return Result.ok(workService.audit(id, dto));
    }
}
