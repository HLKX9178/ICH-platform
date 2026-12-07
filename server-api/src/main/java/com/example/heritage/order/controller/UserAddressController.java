package com.example.heritage.order.controller;

import com.example.heritage.common.result.Result;
import com.example.heritage.order.dto.AddressSaveDTO;
import com.example.heritage.order.service.AddressService;
import com.example.heritage.order.vo.AddressVO;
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
 * 收货地址。全部接口都只操作"自己的"地址，不收账号 ID。
 */
@Tag(name = "收货地址")
@RestController
@RequestMapping("/user/addresses")
@RequiredArgsConstructor
public class UserAddressController {

    private final AddressService addressService;

    @Operation(summary = "我的地址列表", description = "默认地址排第一")
    @GetMapping
    public Result<List<AddressVO>> list() {
        return Result.ok(addressService.list());
    }

    @Operation(summary = "新增地址", description = "第一条地址自动设为默认")
    @PostMapping
    public Result<AddressVO> create(@Valid @RequestBody AddressSaveDTO dto) {
        return Result.ok(addressService.create(dto));
    }

    @Operation(summary = "修改地址")
    @PostMapping("/{id}")
    public Result<AddressVO> update(@PathVariable Long id, @Valid @RequestBody AddressSaveDTO dto) {
        return Result.ok(addressService.update(id, dto));
    }

    @Operation(summary = "删除地址", description = "删除默认地址后不会自动指定新的默认")
    @PostMapping("/{id}/delete")
    public Result<Void> delete(@PathVariable Long id) {
        addressService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "设为默认地址", description = "会把该账号其他地址的默认标记清掉")
    @PostMapping("/{id}/default")
    public Result<AddressVO> setDefault(@PathVariable Long id) {
        return Result.ok(addressService.setDefault(id));
    }
}
