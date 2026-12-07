package com.example.heritage.account.controller;

import com.example.heritage.account.dto.InheritorAuditDTO;
import com.example.heritage.account.service.InheritorAuditService;
import com.example.heritage.account.vo.AdminInheritorVO;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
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
 * 后台：传承人入驻审核。
 *
 * <p>路径在 {@code /admin/**} 下，安全配置已限制 ADMIN；
 * 方法级再加一道，避免将来 URL 规则被改动后权限跟着丢。</p>
 */
@Tag(name = "传承人审核")
@RestController
@RequestMapping("/admin/inheritors")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminInheritorController {

    private final InheritorAuditService inheritorAuditService;

    @Operation(summary = "传承人档案分页列表", description = "默认按提交时间正序，待审核的排在前面便于处理")
    @GetMapping
    public Result<PageResult<AdminInheritorVO>> page(@RequestParam(required = false) AuditStatus auditStatus,
                                                     @RequestParam(required = false) String keyword,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "10") int size) {
        return Result.ok(inheritorAuditService.page(auditStatus, keyword, page, size));
    }

    @Operation(summary = "审核传承人档案", description = "结论为 REJECTED 时必须填写审核意见")
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody InheritorAuditDTO dto) {
        inheritorAuditService.audit(id, dto);
        return Result.ok();
    }
}
