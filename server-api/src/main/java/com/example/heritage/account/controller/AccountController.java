package com.example.heritage.account.controller;

import com.example.heritage.account.dto.ChangePasswordDTO;
import com.example.heritage.account.dto.ProfileUpdateDTO;
import com.example.heritage.account.service.AccountService;
import com.example.heritage.account.vo.ProfileVO;
import com.example.heritage.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 个人资料与密码，作用于"当前登录者自己"。
 *
 * <p>接口不接受账号 ID：归属校验靠"根本没有可传的参数"来保证，
 * 比传 ID 再比对更不容易漏。</p>
 */
@Tag(name = "个人资料")
@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @Operation(summary = "查看个人资料")
    @GetMapping("/profile")
    public Result<ProfileVO> profile() {
        return Result.ok(accountService.myProfile());
    }

    @Operation(summary = "更新个人资料", description = "字段可选，传 null 表示不修改")
    @PostMapping("/profile")
    public Result<ProfileVO> updateProfile(@Valid @RequestBody ProfileUpdateDTO dto) {
        return Result.ok(accountService.updateProfile(dto));
    }

    @Operation(summary = "修改密码", description = "需要旧密码；成功后该账号全部刷新令牌失效，需重新登录")
    @PostMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        accountService.changePassword(dto);
        return Result.ok();
    }
}
