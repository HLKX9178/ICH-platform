package com.example.heritage.account.controller;

import com.example.heritage.account.service.PublicInheritorService;
import com.example.heritage.account.vo.PublicInheritorDetailVO;
import com.example.heritage.account.vo.PublicInheritorVO;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.lineage.service.LineageService;
import com.example.heritage.lineage.vo.LineageGraphVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台传承人接口，游客可访问。
 *
 * <p>星图单独一个接口而不是塞进详情：详情已经带了四块内容，
 * 用户点开"师承谱系"标签时才需要更深两层的节点，按需加载更省。</p>
 */
@Tag(name = "传承人（公开）")
@RestController
@RequestMapping("/public/inheritors")
@RequiredArgsConstructor
public class PublicInheritorController {

    private final PublicInheritorService publicInheritorService;
    private final LineageService lineageService;

    @Operation(summary = "传承人分页列表", description = "只返回已通过审核的传承人；支持姓名/流派关键字与领域码筛选")
    @GetMapping
    public Result<PageResult<PublicInheritorVO>> page(@RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) String fieldCode,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(publicInheritorService.page(keyword, fieldCode, page, size));
    }

    @Operation(summary = "传承人详情", description = "含档案、已发布项目、代表作与一层师承；未通过审核返回 404")
    @GetMapping("/{id}")
    public Result<PublicInheritorDetailVO> detail(@PathVariable Long id) {
        return Result.ok(publicInheritorService.detail(id));
    }

    @Operation(summary = "师承星图", description = "双向展开 depth 层（默认 2、上限 4），只含已通过审核的传承人")
    @GetMapping("/{id}/lineage")
    public Result<LineageGraphVO> lineage(@PathVariable Long id,
                                          @RequestParam(defaultValue = "2") int depth) {
        return Result.ok(lineageService.publicGraph(id, depth));
    }
}
