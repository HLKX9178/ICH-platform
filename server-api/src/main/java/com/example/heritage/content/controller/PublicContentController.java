package com.example.heritage.content.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.content.enums.ActivityState;
import com.example.heritage.content.service.ActivityService;
import com.example.heritage.content.service.ArticleService;
import com.example.heritage.content.vo.ActivityDetailVO;
import com.example.heritage.content.vo.ActivityListVO;
import com.example.heritage.content.vo.ArticleDetailVO;
import com.example.heritage.content.vo.ArticleListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 资讯与活动的前台接口，游客可读。
 *
 * <p>活动详情会"顺带"识别登录身份：带了 token 就返回 `mySignup`，
 * 没带就为 null。因此这两个接口在 {@code /public/**} 下放行，
 * 而不是再提供一份 {@code /user/activities/{id}} 的重复接口。</p>
 */
@Tag(name = "资讯与活动（公开）")
@RestController
@RequestMapping("/public")
@RequiredArgsConstructor
public class PublicContentController {

    private final ArticleService articleService;
    private final ActivityService activityService;

    @Operation(summary = "资讯分页列表", description = "只含已发布；置顶优先，其次按排序值与发布时间")
    @GetMapping("/articles")
    public Result<PageResult<ArticleListVO>> articles(@RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) Long projectId,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(articleService.publicPage(keyword, projectId, page, size));
    }

    @Operation(summary = "资讯详情", description = "浏览量自增；草稿与下架返回 404")
    @GetMapping("/articles/{id}")
    public Result<ArticleDetailVO> article(@PathVariable Long id) {
        return Result.ok(articleService.publicDetail(id));
    }

    @Operation(summary = "活动分页列表",
            description = "只含审核通过；state 可按即将开始/进行中/已结束筛选，按开始时间升序")
    @GetMapping("/activities")
    public Result<PageResult<ActivityListVO>> activities(@RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) Long projectId,
                                                         @RequestParam(required = false) Long inheritorId,
                                                         @RequestParam(required = false) ActivityState state,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size) {
        return Result.ok(activityService.publicPage(keyword, projectId, inheritorId, state, page, size));
    }

    @Operation(summary = "活动详情", description = "登录时附带 mySignup，未登录为 null")
    @GetMapping("/activities/{id}")
    public Result<ActivityDetailVO> activity(@PathVariable Long id) {
        return Result.ok(activityService.publicDetail(id));
    }
}
