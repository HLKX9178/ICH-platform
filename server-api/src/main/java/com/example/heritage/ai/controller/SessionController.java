package com.example.heritage.ai.controller;

import com.example.heritage.ai.service.SessionService;
import com.example.heritage.ai.vo.AiMessageVO;
import com.example.heritage.ai.vo.AiSessionVO;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 我的 AI 会话。
 */
@Tag(name = "AI 会话")
@RestController
@RequestMapping("/api/ai/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @Operation(summary = "我的会话分页", description = "按最后消息时间倒序；游客会话不在此列")
    @GetMapping
    public Result<PageResult<AiSessionVO>> mySessions(@RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(sessionService.mySessions(page, size));
    }

    @Operation(summary = "会话消息分页", description = "按时间正序；含引用来源快照")
    @GetMapping("/{id}/messages")
    public Result<PageResult<AiMessageVO>> messages(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return Result.ok(sessionService.messages(id, page, size));
    }

    @Operation(summary = "删除会话", description = "消息随之级联删除")
    @PostMapping("/{id}/delete")
    public Result<Void> remove(@PathVariable Long id) {
        sessionService.remove(id);
        return Result.ok();
    }
}
