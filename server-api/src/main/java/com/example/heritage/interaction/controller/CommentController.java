package com.example.heritage.interaction.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.interaction.dto.CommentDTO;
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
 * 我的评论：发表、删除、查看。
 *
 * <p>读评论走 {@code /public/comments}，这里只放写操作与"我的"视角。</p>
 */
@Tag(name = "我的评论")
@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "发表评论", description = "只支持一级评论；商品不支持评论；必须登录")
    @PostMapping
    public Result<CommentVO> add(@RequestBody @Valid CommentDTO dto) {
        return Result.ok(commentService.add(dto));
    }

    @Operation(summary = "删除自己的评论", description = "硬删除；别人的评论返回 40302")
    @PostMapping("/{id}/delete")
    public Result<Void> remove(@PathVariable Long id) {
        commentService.removeOwn(id);
        return Result.ok();
    }

    @Operation(summary = "我的评论分页", description = "包含自己已被判违规的评论，violation=true")
    @GetMapping("/mine")
    public Result<PageResult<CommentVO>> mine(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return Result.ok(commentService.myPage(page, size));
    }
}
