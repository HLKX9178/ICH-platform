package com.example.heritage.heritage.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.heritage.dto.MediaSaveDTO;
import com.example.heritage.heritage.dto.ProjectInheritorsDTO;
import com.example.heritage.heritage.dto.ProjectSaveDTO;
import com.example.heritage.heritage.dto.ProjectStatusDTO;
import com.example.heritage.heritage.dto.TimelineSaveDTO;
import com.example.heritage.heritage.enums.ProjectLevel;
import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.heritage.service.ProjectService;
import com.example.heritage.heritage.service.TimelineService;
import com.example.heritage.heritage.vo.InheritorBriefVO;
import com.example.heritage.heritage.vo.MediaVO;
import com.example.heritage.heritage.vo.ProjectDetailVO;
import com.example.heritage.heritage.vo.ProjectListVO;
import com.example.heritage.heritage.vo.TimelineVO;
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

import java.util.List;

/**
 * 后台项目管理。
 *
 * <p>媒体与传承人关联用独立的 {@code /save} 接口：两类数据都是"整组替换"，
 * 混进项目编辑表单会让一次保存同时改动三张表，出错时很难定位是哪一块写坏的。</p>
 */
@Tag(name = "项目管理")
@RestController
@RequestMapping("/admin/heritage-projects")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminProjectController {

    private final ProjectService projectService;
    private final TimelineService timelineService;

    @Operation(summary = "项目分页列表", description = "含草稿与已下架；支持门类、级别、状态、关键字筛选")
    @GetMapping
    public Result<PageResult<ProjectListVO>> page(@RequestParam(required = false) Long categoryId,
                                                  @RequestParam(required = false) ProjectLevel level,
                                                  @RequestParam(required = false) PublishStatus status,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(projectService.adminPage(categoryId, level, status, keyword, page, size));
    }

    @Operation(summary = "项目详情（编辑用）")
    @GetMapping("/{id}")
    public Result<ProjectDetailVO> detail(@PathVariable Long id) {
        return Result.ok(projectService.adminDetail(id));
    }

    @Operation(summary = "新增项目", description = "初始状态为 DRAFT，需单独调用发布接口")
    @PostMapping
    public Result<ProjectDetailVO> create(@Valid @RequestBody ProjectSaveDTO dto) {
        return Result.ok(projectService.create(dto));
    }

    @Operation(summary = "修改项目")
    @PostMapping("/{id}")
    public Result<ProjectDetailVO> update(@PathVariable Long id, @Valid @RequestBody ProjectSaveDTO dto) {
        return Result.ok(projectService.update(id, dto));
    }

    @Operation(summary = "发布 / 下架", description = "发布前必须有封面与摘要")
    @PostMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @Valid @RequestBody ProjectStatusDTO dto) {
        projectService.changeStatus(id, dto);
        return Result.ok();
    }

    @Operation(summary = "删除项目", description = "媒体与关联关系由数据库级联清理")
    @PostMapping("/{id}/delete")
    public Result<Void> delete(@PathVariable Long id) {
        projectService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "项目时空卡（后台）", description = "草稿也能读，用于编辑时间轴")
    @GetMapping("/{id}/timeline")
    public Result<TimelineVO> timeline(@PathVariable Long id) {
        return Result.ok(timelineService.adminTimeline(id));
    }

    @Operation(summary = "整组保存时间轴", description = "先删后插，传空数组表示清空；返回保存后的完整时间轴")
    @PostMapping("/{id}/timeline/save")
    public Result<TimelineVO> saveTimeline(@PathVariable Long id, @Valid @RequestBody TimelineSaveDTO dto) {
        return Result.ok(timelineService.save(id, dto));
    }

    @Operation(summary = "整组保存项目媒体", description = "传空数组表示清空")
    @PostMapping("/{id}/media/save")
    public Result<List<MediaVO>> saveMedia(@PathVariable Long id, @Valid @RequestBody MediaSaveDTO dto) {
        return Result.ok(projectService.saveMedia(id, dto));
    }

    @Operation(summary = "整组保存关联传承人", description = "传的是传承人档案 ID，不是账号 ID")
    @PostMapping("/{id}/inheritors/save")
    public Result<List<InheritorBriefVO>> saveInheritors(@PathVariable Long id,
                                                         @Valid @RequestBody ProjectInheritorsDTO dto) {
        return Result.ok(projectService.saveInheritors(id, dto));
    }
}
