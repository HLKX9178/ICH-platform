package com.example.heritage.order.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.order.dto.OrderShipDTO;
import com.example.heritage.order.enums.OrderStatus;
import com.example.heritage.order.service.OrderService;
import com.example.heritage.order.vo.OrderDetailVO;
import com.example.heritage.order.vo.OrderListVO;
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
 * 传承人工作台：卖出的订单。
 *
 * <p>只能看到"订单的卖家是自己"的那些，因为一个订单只含一位传承人的商品。</p>
 */
@Tag(name = "我的订单（卖家）")
@RestController
@RequestMapping("/inheritor/orders")
@PreAuthorize("hasAnyRole('INHERITOR','ADMIN')")
@RequiredArgsConstructor
public class InheritorOrderController {

    private final OrderService orderService;

    @Operation(summary = "卖出的订单分页", description = "可按状态筛选；按下单时间倒序")
    @GetMapping
    public Result<PageResult<OrderListVO>> page(@RequestParam(required = false) OrderStatus status,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return Result.ok(orderService.sellerPage(status, page, size));
    }

    @Operation(summary = "订单详情（卖家视角）", description = "含收货人与明细，用于打包发货")
    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.sellerDetail(id));
    }

    @Operation(summary = "发货", description = "仅已支付可发货；运单号可空")
    @PostMapping("/{id}/ship")
    public Result<OrderDetailVO> ship(@PathVariable Long id, @Valid @RequestBody OrderShipDTO dto) {
        return Result.ok(orderService.ship(id, dto));
    }
}
