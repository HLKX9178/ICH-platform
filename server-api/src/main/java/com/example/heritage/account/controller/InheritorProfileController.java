package com.example.heritage.account.controller;

import com.example.heritage.account.dto.InheritorProfileUpdateDTO;
import com.example.heritage.account.service.InheritorProfileService;
import com.example.heritage.account.vo.InheritorProfileVO;
import com.example.heritage.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 传承人维护自己的档案。
 *
 * <p>路径前缀 {@code /inheritor/**}，安全配置要求 INHERITOR 或 ADMIN；
 * 管理员走这里是为了"代看/代改"时不用另写一套接口。</p>
 */
@Tag(name = "传承人档案")
@RestController
@RequestMapping("/inheritor/profile")
@RequiredArgsConstructor
public class InheritorProfileController {

    private final InheritorProfileService inheritorProfileService;

    @Operation(summary = "查看我的传承人档案", description = "含审核状态与审核意见")
    @GetMapping
    public Result<InheritorProfileVO> mine() {
        return Result.ok(inheritorProfileService.mine());
    }

    @Operation(summary = "更新我的传承人档案",
            description = "已通过的档案被修改后会退回待审核，上一轮审核意见清空")
    @PostMapping
    public Result<InheritorProfileVO> update(@Valid @RequestBody InheritorProfileUpdateDTO dto) {
        return Result.ok(inheritorProfileService.update(dto));
    }
}
