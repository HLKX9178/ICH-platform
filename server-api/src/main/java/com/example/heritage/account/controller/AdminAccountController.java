package com.example.heritage.account.controller;

import com.example.heritage.account.dto.AccountStatusDTO;
import com.example.heritage.account.dto.AdminResetPasswordDTO;
import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.account.enums.AccountStatus;
import com.example.heritage.account.service.AdminAccountService;
import com.example.heritage.account.vo.AccountListVO;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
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
 * 后台账号管理。
 *
 * <p>路径已被安全配置限制为 ADMIN，这里再加 {@code @PreAuthorize} 是第二道锁：
 * 将来有人改了 URL 规则或把方法挪到别的路径下，权限不会跟着丢。</p>
 */
@Tag(name = "账号管理")
@RestController
@RequestMapping("/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    @Operation(summary = "账号分页列表", description = "支持用户名模糊搜索、角色与状态筛选，按创建时间倒序")
    @GetMapping
    public Result<PageResult<AccountListVO>> page(@RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) AccountRole role,
                                                  @RequestParam(required = false) AccountStatus status,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adminAccountService.page(keyword, role, status, page, size));
    }

    @Operation(summary = "启用 / 禁用账号", description = "禁用后立即吊销其全部刷新令牌；不能禁用自己")
    @PostMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @Valid @RequestBody AccountStatusDTO dto) {
        adminAccountService.changeStatus(id, dto);
        return Result.ok();
    }

    @Operation(summary = "重置账号密码", description = "由管理员指定新密码；重置后该账号需重新登录")
    @PostMapping("/{id}/password/reset")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody AdminResetPasswordDTO dto) {
        adminAccountService.resetPassword(id, dto);
        return Result.ok();
    }
}
