package com.example.heritage.interaction.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.interaction.dto.FollowDTO;
import com.example.heritage.interaction.service.FollowService;
import com.example.heritage.interaction.vo.FollowVO;
import com.example.heritage.interaction.vo.InteractionStateVO;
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
 * 我的关注。
 *
 * <p>关注对象是传承人档案（不是账号），因此入参与出参都用 {@code inheritorId}。</p>
 */
@Tag(name = "我的关注")
@RestController
@RequestMapping("/api/follows")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @Operation(summary = "关注传承人", description = "传承人须已通过审核；不能关注自己；重复关注返回 40905")
    @PostMapping
    public Result<FollowVO> add(@RequestBody @Valid FollowDTO dto) {
        return Result.ok(followService.add(dto));
    }

    @Operation(summary = "取消关注", description = "只能取消自己的关注")
    @PostMapping("/{id}/delete")
    public Result<Void> remove(@PathVariable Long id) {
        followService.remove(id);
        return Result.ok();
    }

    @Operation(summary = "我的关注分页")
    @GetMapping
    public Result<PageResult<FollowVO>> myFollows(@RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(followService.myPage(page, size));
    }

    @Operation(summary = "关注状态", description = "传承人主页决定按钮文案用")
    @GetMapping("/state")
    public Result<InteractionStateVO> state(@RequestParam Long inheritorId) {
        return Result.ok(followService.state(inheritorId));
    }
}
