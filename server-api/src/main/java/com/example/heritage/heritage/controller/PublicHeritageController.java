package com.example.heritage.heritage.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.heritage.enums.ProjectLevel;
import com.example.heritage.heritage.service.CategoryService;
import com.example.heritage.heritage.service.ProjectService;
import com.example.heritage.heritage.service.TimelineService;
import com.example.heritage.heritage.vo.CategoryVO;
import com.example.heritage.heritage.vo.ProjectDetailVO;
import com.example.heritage.heritage.vo.ProjectListVO;
import com.example.heritage.heritage.vo.TimelineVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台只读接口，游客可访问。
 *
 * <p>与后台接口分开成两个 Controller，而不是用同一个方法判断角色：
 * 公开接口一旦混进"已登录能看到草稿"的分支，就很容易写漏条件把草稿泄出去。</p>
 */
@Tag(name = "非遗内容（公开）")
@RestController
@RequestMapping("/public")
@RequiredArgsConstructor
public class PublicHeritageController {

    private final CategoryService categoryService;
    private final ProjectService projectService;
    private final TimelineService timelineService;

    @Operation(summary = "门类列表", description = "只返回启用中的门类，前台当筛选字典用")
    @GetMapping("/categories")
    public Result<List<CategoryVO>> categories() {
        return Result.ok(categoryService.list(true));
    }

    @Operation(summary = "项目分页列表", description = "只返回已发布项目；支持门类、级别、关键字筛选")
    @GetMapping("/heritage-projects")
    public Result<PageResult<ProjectListVO>> projects(@RequestParam(required = false) Long categoryId,
                                                      @RequestParam(required = false) ProjectLevel level,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(projectService.publicPage(categoryId, level, keyword, page, size));
    }

    @Operation(summary = "项目详情", description = "累加浏览量；未发布或不存在都返回 404")
    @GetMapping("/heritage-projects/{id}")
    public Result<ProjectDetailVO> projectDetail(@PathVariable Long id) {
        return Result.ok(projectService.publicDetail(id));
    }

    @Operation(summary = "项目时空卡", description = "起源地 + 时间轴节点；未发布项目 404，无节点时 events 为空数组")
    @GetMapping("/heritage-projects/{id}/timeline")
    public Result<TimelineVO> timeline(@PathVariable Long id) {
        return Result.ok(timelineService.publicTimeline(id));
    }
}
