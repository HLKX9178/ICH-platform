package com.example.heritage.content.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.content.dto.SignupDTO;
import com.example.heritage.content.enums.SignupStatus;
import com.example.heritage.content.service.SignupService;
import com.example.heritage.content.vo.SignupVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 买家侧报名接口。
 *
 * <p>路径里没有账号 ID：当前账号由登录态决定，不存在"忘校验归属"的入口。</p>
 */
@Tag(name = "我的报名")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserSignupController {

    private final SignupService signupService;

    @Operation(summary = "报名活动", description = "报名窗口内、名额未满、未重复报名")
    @PostMapping("/activities/{id}/signup")
    public Result<SignupVO> signup(@PathVariable Long id,
                                   @RequestBody(required = false) @Valid SignupDTO dto) {
        return Result.ok(signupService.signup(id, dto));
    }

    @Operation(summary = "我的报名分页", description = "可按状态筛选；已取消的记录保留可查")
    @GetMapping("/signups")
    public Result<PageResult<SignupVO>> mySignups(@RequestParam(required = false) SignupStatus status,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(signupService.myPage(status, page, size));
    }

    @Operation(summary = "取消报名", description = "已签到的报名不能取消；取消后名额自动释放")
    @PostMapping("/signups/{id}/cancel")
    public Result<SignupVO> cancel(@PathVariable Long id) {
        return Result.ok(signupService.cancel(id));
    }
}
