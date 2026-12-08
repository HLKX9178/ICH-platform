package com.example.heritage.ai.controller;

import com.example.heritage.ai.service.IdentifyService;
import com.example.heritage.ai.vo.IdentifyVO;
import com.example.heritage.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 拍图识非遗。
 *
 * <p>游客可用（未登录也能试），因此按 IP 限流；登录用户按账号限流。
 * 限流在 Service 里做，Controller 只管收文件。</p>
 */
@Tag(name = "AI 拍图识别")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class IdentifyController {

    private final IdentifyService identifyService;

    @Operation(summary = "识别图片中的非遗元素",
            description = "单图，≤2MB；返回结构化卡片与站内相关三组链接")
    @PostMapping(value = "/identify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<IdentifyVO> identify(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        return Result.ok(identifyService.identify(file, request.getRemoteAddr()));
    }
}
