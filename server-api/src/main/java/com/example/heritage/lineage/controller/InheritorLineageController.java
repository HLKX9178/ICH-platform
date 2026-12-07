package com.example.heritage.lineage.controller;

import com.example.heritage.common.result.Result;
import com.example.heritage.lineage.service.LineageService;
import com.example.heritage.lineage.vo.LineageGraphVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 传承人工作台：我的师承。
 *
 * <p>只返回一层直接关系。工作台是"我要维护什么"的地方，隔代谱系交给前台星图去看。</p>
 */
@Tag(name = "我的师承")
@RestController
@RequestMapping("/inheritor/lineage")
@PreAuthorize("hasAnyRole('INHERITOR','ADMIN')")
@RequiredArgsConstructor
public class InheritorLineageController {

    private final LineageService lineageService;

    @Operation(summary = "我的师承", description = "返回直接师父与直接徒弟，同时给出可绘图的 nodes/links")
    @GetMapping
    public Result<LineageGraphVO> mine() {
        return Result.ok(lineageService.mine());
    }
}
