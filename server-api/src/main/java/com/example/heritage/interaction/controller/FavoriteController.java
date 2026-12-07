package com.example.heritage.interaction.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.interaction.dto.FavoriteDTO;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.service.FavoriteService;
import com.example.heritage.interaction.vo.FavoriteVO;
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
 * 我的收藏。
 *
 * <p>路径里没有账号 ID：当前账号由登录态决定，不存在"传别人 ID 看别人收藏"的入口。</p>
 */
@Tag(name = "我的收藏")
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @Operation(summary = "收藏", description = "对象必须存在且公开；重复收藏返回 40905")
    @PostMapping
    public Result<FavoriteVO> add(@RequestBody @Valid FavoriteDTO dto) {
        return Result.ok(favoriteService.add(dto));
    }

    @Operation(summary = "取消收藏", description = "只能取消自己的收藏")
    @PostMapping("/{id}/delete")
    public Result<Void> remove(@PathVariable Long id) {
        favoriteService.remove(id);
        return Result.ok();
    }

    @Operation(summary = "我的收藏分页", description = "可按对象类型筛选；已下架的对象仍返回，available=false")
    @GetMapping
    public Result<PageResult<FavoriteVO>> myFavorites(@RequestParam(required = false) BusinessType businessType,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(favoriteService.myPage(businessType, page, size));
    }

    @Operation(summary = "收藏状态", description = "详情页决定按钮文案用；未收藏时 id 为 null、active 为 false")
    @GetMapping("/state")
    public Result<InteractionStateVO> state(@RequestParam BusinessType businessType,
                                            @RequestParam Long businessId) {
        return Result.ok(favoriteService.state(businessType, businessId));
    }
}
