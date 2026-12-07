package com.example.heritage.interaction.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.service.CommentService;
import com.example.heritage.interaction.service.FavoriteService;
import com.example.heritage.interaction.service.FollowService;
import com.example.heritage.interaction.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 互动相关的游客可读接口：评论列表、各种计数。
 *
 * <p>挂在 {@code /public} 下意味着不带 token 也能访问。
 * 评论列表本身是公开内容，不需要登录；其中的 {@code mine} 字段在未登录时恒为 false。</p>
 *
 * <p>计数接口都是批量的：详情页要显示"收藏 12 · 评论 3"，列表页一屏十个对象也要角标，
 * 逐个对象发请求会把首屏请求数放大十倍。</p>
 */
@Tag(name = "互动-公开读")
@RestController
@RequestMapping("/public")
@RequiredArgsConstructor
public class PublicInteractionController {

    private final CommentService commentService;
    private final FavoriteService favoriteService;
    private final FollowService followService;

    @Operation(summary = "评论列表", description = "只返回未违规的评论；未登录也可访问")
    @GetMapping("/comments")
    public Result<PageResult<CommentVO>> comments(@RequestParam BusinessType businessType,
                                                  @RequestParam Long businessId,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(commentService.publicPage(businessType, businessId, page, size));
    }

    @Operation(summary = "批量评论数", description = "违规评论不计入；一次最多 100 个对象")
    @GetMapping("/comments/count")
    public Result<Map<Long, Long>> commentCounts(@RequestParam BusinessType businessType,
                                                 @RequestParam List<Long> businessIds) {
        return Result.ok(commentService.counts(businessType, businessIds));
    }

    @Operation(summary = "批量收藏数", description = "一次最多 100 个对象")
    @GetMapping("/favorites/count")
    public Result<Map<Long, Long>> favoriteCounts(@RequestParam BusinessType businessType,
                                                  @RequestParam List<Long> businessIds) {
        return Result.ok(favoriteService.counts(businessType, businessIds));
    }

    @Operation(summary = "批量粉丝数", description = "一次最多 100 个传承人")
    @GetMapping("/follows/count")
    public Result<Map<Long, Long>> followCounts(@RequestParam List<Long> inheritorIds) {
        return Result.ok(followService.fansCounts(inheritorIds));
    }

    @Operation(summary = "单个传承人的粉丝数", description = "传承人主页头部用")
    @GetMapping("/follows/fans")
    public Result<Long> fans(@RequestParam Long inheritorId) {
        return Result.ok(followService.fansCount(inheritorId));
    }
}
