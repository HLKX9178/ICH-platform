package com.example.heritage.lineage.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.lineage.dto.LineageSaveDTO;
import com.example.heritage.lineage.service.LineageService;
import com.example.heritage.lineage.vo.LineageRelationVO;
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

/**
 * 后台师承关系管理。
 *
 * <p>关系由管理员统一登记，不开放给传承人自助：师承是有争议的内容
 * （同一人可能自称某位大师之徒），让当事人自己填等于放弃审核。</p>
 */
@Tag(name = "师承管理")
@RestController
@RequestMapping("/admin/lineage")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminLineageController {

    private final LineageService lineageService;

    @Operation(summary = "师承关系分页", description = "可按师父或徒弟的档案 ID 筛选")
    @GetMapping
    public Result<PageResult<LineageRelationVO>> page(@RequestParam(required = false) Long masterId,
                                                      @RequestParam(required = false) Long apprenticeId,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(lineageService.page(masterId, apprenticeId, page, size));
    }

    @Operation(summary = "登记师承关系",
            description = "双方都必须是已通过审核的传承人；成环会被拒绝并返回 40902")
    @PostMapping
    public Result<LineageRelationVO> create(@Valid @RequestBody LineageSaveDTO dto) {
        return Result.ok(lineageService.create(dto));
    }

    @Operation(summary = "删除师承关系", description = "只删关系，不影响双方的档案")
    @PostMapping("/{id}/delete")
    public Result<Void> delete(@PathVariable Long id) {
        lineageService.delete(id);
        return Result.ok();
    }
}
