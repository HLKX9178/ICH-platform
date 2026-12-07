package com.example.heritage.content.controller;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.content.dto.ActivityAuditDTO;
import com.example.heritage.content.service.ActivityService;
import com.example.heritage.content.vo.ActivityDetailVO;
import com.example.heritage.content.vo.ActivityListVO;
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
 * 后台活动审核。
 */
@Tag(name = "活动审核")
@RestController
@RequestMapping("/admin/activities")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminActivityController {

    private final ActivityService activityService;

    @Operation(summary = "活动审核队列", description = "可按状态与标题关键字筛选；不传状态即全部")
    @GetMapping
    public Result<PageResult<ActivityListVO>> page(@RequestParam(required = false) AuditStatus auditStatus,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return Result.ok(activityService.adminPage(auditStatus, keyword, page, size));
    }

    @Operation(summary = "活动详情（审核用）", description = "含时间窗、名额、场地与地址，便于判断信息是否完整")
    @GetMapping("/{id}")
    public Result<ActivityDetailVO> detail(@PathVariable Long id) {
        return Result.ok(activityService.adminDetail(id));
    }

    @Operation(summary = "审核活动", description = "通过或驳回；驳回必须填写意见")
    @PostMapping("/{id}/audit")
    public Result<ActivityDetailVO> audit(@PathVariable Long id, @Valid @RequestBody ActivityAuditDTO dto) {
        return Result.ok(activityService.audit(id, dto));
    }
}
