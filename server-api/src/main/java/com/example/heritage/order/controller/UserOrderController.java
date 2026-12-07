package com.example.heritage.order.controller;

import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.result.Result;
import com.example.heritage.order.dto.OrderCreateDTO;
import com.example.heritage.order.enums.OrderStatus;
import com.example.heritage.order.service.OrderService;
import com.example.heritage.order.vo.OrderDetailVO;
import com.example.heritage.order.vo.OrderListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 买家订单。
 *
 * <p>支付是"模拟支付"：没有接网关，调用即视为付款成功。
 * 真实支付需要回调验签与幂等，本期不做，接口文档里已如实标注。</p>
 */
@Tag(name = "我的订单")
@RestController
@RequestMapping("/user/orders")
@RequiredArgsConstructor
public class UserOrderController {

    private final OrderService orderService;

    @Operation(summary = "创建订单",
            description = "按购物车条目下单；价格与总额由后端重算，跨传承人会要求分开下单")
    @PostMapping
    public Result<OrderDetailVO> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.ok(orderService.create(dto));
    }

    @Operation(summary = "我的订单分页", description = "可按状态筛选；按下单时间倒序")
    @GetMapping
    public Result<PageResult<OrderListVO>> page(@RequestParam(required = false) OrderStatus status,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return Result.ok(orderService.myPage(status, page, size));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.myDetail(id));
    }

    @Operation(summary = "模拟支付", description = "仅待支付且未超时可支付")
    @PostMapping("/{id}/pay")
    public Result<OrderDetailVO> pay(@PathVariable Long id) {
        return Result.ok(orderService.pay(id));
    }

    @Operation(summary = "取消订单", description = "仅待支付可取消；取消后库存回补")
    @PostMapping("/{id}/cancel")
    public Result<OrderDetailVO> cancel(@PathVariable Long id) {
        return Result.ok(orderService.cancel(id));
    }

    @Operation(summary = "确认收货", description = "仅已发货可确认")
    @PostMapping("/{id}/confirm")
    public Result<OrderDetailVO> confirm(@PathVariable Long id) {
        return Result.ok(orderService.confirm(id));
    }
}
