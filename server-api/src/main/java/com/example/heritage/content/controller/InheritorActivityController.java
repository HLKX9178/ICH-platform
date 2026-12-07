package com.example.heritage.content.controller;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.content.dto.ActivitySaveDTO;
import com.example.heritage.content.enums.SignupStatus;
import com.example.heritage.content.service.ActivityService;
import com.example.heritage.content.service.SignupService;
import com.example.heritage.content.vo.ActivityDetailVO;
import com.example.heritage.content.vo.ActivityListVO;
import com.example.heritage.content.vo.SignupVO;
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
 * 传承人工作台：活动的发布、维护与报名名单。
 *
 * <p>路径都在 {@code /inheritor/**} 下，按角色拦截；资源归属在 Service 里校验，
 * 因为路由只能判断"是不是传承人"，判不了"是不是你的活动"。</p>
 */
@Tag(name = "我的活动")
@RestController
@RequestMapping("/inheritor")
@PreAuthorize("hasAnyRole('INHERITOR', 'ADMIN')")
@RequiredArgsConstructor
public class InheritorActivityController {

    private final ActivityService activityService;
    private final SignupService signupService;

    @Operation(summary = "我的活动分页", description = "含待审/驳回；可按审核状态筛选")
    @GetMapping("/activities")
    public Result<PageResult<ActivityListVO>> page(@RequestParam(required = false) AuditStatus auditStatus,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size) {
        return Result.ok(activityService.myPage(auditStatus, page, size));
    }

    @Operation(summary = "我的活动详情")
    @GetMapping("/activities/{id}")
    public Result<ActivityDetailVO> detail(@PathVariable Long id) {
        return Result.ok(activityService.myDetail(id));
    }

    @Operation(summary = "发布活动", description = "档案通过审核后才能发布；初始状态待审核")
    @PostMapping("/activities")
    public Result<ActivityDetailVO> create(@Valid @RequestBody ActivitySaveDTO dto) {
        return Result.ok(activityService.create(dto));
    }

    @Operation(summary = "修改活动", description = "已通过的活动修改后退回待审核")
    @PostMapping("/activities/{id}")
    public Result<ActivityDetailVO> update(@PathVariable Long id, @Valid @RequestBody ActivitySaveDTO dto) {
        return Result.ok(activityService.update(id, dto));
    }

    @Operation(summary = "删除活动", description = "已有人报名时不允许删除")
    @PostMapping("/activities/{id}/delete")
    public Result<Void> delete(@PathVariable Long id) {
        activityService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "报名名单", description = "默认含全部状态；可按状态筛选，按报名顺序升序")
    @GetMapping("/activities/{id}/signups")
    public Result<PageResult<SignupVO>> signups(@PathVariable Long id,
                                                @RequestParam(required = false) SignupStatus status,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return Result.ok(signupService.activitySignups(id, status, page, size));
    }

    @Operation(summary = "现场签到", description = "活动开始前 60 分钟开放，结束后 24 小时内可补签")
    @PostMapping("/signups/{id}/checkin")
    public Result<SignupVO> checkIn(@PathVariable Long id) {
        return Result.ok(signupService.checkIn(id));
    }
}
