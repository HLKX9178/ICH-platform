package com.example.heritage.ai.controller;

import com.example.heritage.ai.dto.ChatDTO;
import com.example.heritage.ai.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI 对话（SSE）。
 *
 * <p>返回的不是 {@code Result}：流式接口没法先包一层统一响应体，
 * 事件里的 {@code error} 事件自带 code 与 message，语义与普通接口一致。</p>
 */
@Tag(name = "AI 对话")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    /**
     * 不写 {@code produces}。
     *
     * <p>写了 {@code text/event-stream} 之后，参数校验失败时全局异常处理器想返回 JSON 会命中
     * 内容协商冲突（Producible Media Types 被固定成 SSE），最终变成 500 而不是 400。
     * 返回值是 {@link SseEmitter}，Spring 仍会按 {@code text/event-stream} 输出，行为不变。</p>
     */
    @Operation(summary = "流式对话",
            description = "返回 text/event-stream，事件顺序：meta → delta* → tool* → sources → done / error")
    @PostMapping("/chat")
    public SseEmitter chat(@RequestBody @Valid ChatDTO dto) {
        return chatService.chat(dto);
    }
}
