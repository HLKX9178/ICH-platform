package com.example.heritage.interaction.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.interaction.dto.CommentViolationDTO;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.service.CommentService;
import com.example.heritage.interaction.vo.CommentVO;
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
 * 后台评论管理。
 *
 * <p>与前台的区别只有两点：能看到违规评论、能标记违规。
 * 没有"回复评论"的能力，因为只做一级评论，官方回应就是再发一条。</p>
 */
@Tag(name = "后台-评论管理")
@RestController
@RequestMapping("/admin/comments")
@RequiredArgsConstructor
public class AdminCommentController {

    private final CommentService commentService;

    @Operation(summary = "评论分页", description = "violation 不传则不过滤；可组合对象类型与对象 ID")
    @GetMapping
    public Result<PageResult<CommentVO>> page(@RequestParam(required = false) BusinessType businessType,
                                              @RequestParam(required = false) Long businessId,
                                              @RequestParam(required = false) Boolean violation,
                                              @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return Result.ok(commentService.adminPage(businessType, businessId, violation, page, size));
    }

    @Operation(summary = "标记/撤销违规", description = "标记时必填说明；撤销同时清掉说明")
    @PostMapping("/{id}/violation")
    public Result<CommentVO> violation(@PathVariable Long id,
                                       @RequestBody @Valid CommentViolationDTO dto) {
        return Result.ok(commentService.markViolation(id, dto));
    }

    @Operation(summary = "管理员删除评论", description = "不做归属校验，留操作日志")
    @PostMapping("/{id}/delete")
    public Result<Void> remove(@PathVariable Long id) {
        commentService.removeByAdmin(id);
        return Result.ok();
    }
}
