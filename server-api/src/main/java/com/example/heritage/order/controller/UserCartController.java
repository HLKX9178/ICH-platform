package com.example.heritage.order.controller;

import com.example.heritage.common.result.Result;
import com.example.heritage.order.dto.CartAddDTO;
import com.example.heritage.order.dto.CartQuantityDTO;
import com.example.heritage.order.service.CartService;
import com.example.heritage.order.vo.CartItemVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 购物车。
 *
 * <p>返回的失效条目带 {@code valid=false} 与原因，前端置灰即可，不要过滤掉——
 * 用户会以为自己误删了商品。</p>
 */
@Tag(name = "购物车")
@RestController
@RequestMapping("/user/cart")
@RequiredArgsConstructor
public class UserCartController {

    private final CartService cartService;

    @Operation(summary = "我的购物车", description = "含商品实时价格、库存与可结算标记")
    @GetMapping
    public Result<List<CartItemVO>> list() {
        return Result.ok(cartService.list());
    }

    @Operation(summary = "加入购物车", description = "同一商品重复加入时累加数量，并校验库存上限 99")
    @PostMapping
    public Result<CartItemVO> add(@Valid @RequestBody CartAddDTO dto) {
        return Result.ok(cartService.add(dto));
    }

    @Operation(summary = "修改数量", description = "只接受 1–99；要删除请用删除接口")
    @PostMapping("/{id}")
    public Result<CartItemVO> update(@PathVariable Long id, @Valid @RequestBody CartQuantityDTO dto) {
        return Result.ok(cartService.updateQuantity(id, dto));
    }

    @Operation(summary = "移出购物车")
    @PostMapping("/{id}/delete")
    public Result<Void> remove(@PathVariable Long id) {
        cartService.remove(id);
        return Result.ok();
    }
}
