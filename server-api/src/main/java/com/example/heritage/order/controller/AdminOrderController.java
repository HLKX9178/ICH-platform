package com.example.heritage.order.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.order.enums.OrderStatus;
import com.example.heritage.order.service.OrderService;
import com.example.heritage.order.vo.OrderDetailVO;
import com.example.heritage.order.vo.OrderListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台订单查询。
 *
 * <p>只读：订单状态流转由买卖双方驱动，管理员不代替他们操作。
 * 需要人工介入的退款本期不做，因此没有"后台改状态"的接口。</p>
 */
@Tag(name = "订单管理")
@RestController
@RequestMapping("/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @Operation(summary = "订单分页", description = "可按状态筛选，按订单号模糊搜索")
    @GetMapping
    public Result<PageResult<OrderListVO>> page(@RequestParam(required = false) OrderStatus status,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return Result.ok(orderService.adminPage(status, keyword, page, size));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.adminDetail(id));
    }
}
