package com.example.heritage.order.service;

import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.order.dto.AddressSaveDTO;
import com.example.heritage.order.entity.Address;
import com.example.heritage.order.repository.AddressRepository;
import com.example.heritage.order.vo.AddressVO;
import com.example.heritage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 收货地址。
 *
 * <p>所有接口都不接收账号 ID，账号只来自登录态——归属校验因此不存在"忘记加"的可能。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AddressService {

    /** 单账号地址上限：再多就该让用户自己整理，而不是无限堆 */
    private static final int MAX_ADDRESSES = 20;

    private final AddressRepository addressRepository;

    @Transactional(readOnly = true)
    public List<AddressVO> list() {
        return addressRepository.findByAccountIdOrderByIsDefaultDescIdDesc(SecurityUtils.currentAccountId())
                .stream().map(AddressVO::from).toList();
    }

    /**
     * 新增地址。
     *
     * <p>第一条地址自动设为默认：否则用户下单时会发现没有任何默认地址可选，
     * 而他明明刚填过。</p>
     */
    @Transactional
    public AddressVO create(AddressSaveDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        List<Address> existing = addressRepository.findByAccountIdOrderByIsDefaultDescIdDesc(accountId);
        if (existing.size() >= MAX_ADDRESSES) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "最多保存 " + MAX_ADDRESSES + " 个收货地址");
        }

        boolean shouldDefault = Boolean.TRUE.equals(dto.isDefault()) || existing.isEmpty();
        if (shouldDefault) {
            addressRepository.clearDefault(accountId);
        }

        Address address = new Address();
        address.setAccountId(accountId);
        apply(address, dto);
        address.setIsDefault(shouldDefault);
        addressRepository.save(address);

        log.info("新增收货地址 id={} accountId={}", address.getId(), accountId);
        return AddressVO.from(address);
    }

    @Transactional
    public AddressVO update(Long id, AddressSaveDTO dto) {
        Address address = requireOwn(id);
        apply(address, dto);

        if (Boolean.TRUE.equals(dto.isDefault()) && !Boolean.TRUE.equals(address.getIsDefault())) {
            addressRepository.clearDefault(address.getAccountId());
            address.setIsDefault(true);
        }
        return AddressVO.from(address);
    }

    /**
     * 删除地址。
     *
     * <p>删掉默认地址后不自动指定新的默认：用户可能是清空重填，
     * 帮他挑一个反而意外。下单时前端会提示"请选择地址"。</p>
     */
    @Transactional
    public void delete(Long id) {
        Address address = requireOwn(id);
        addressRepository.delete(address);
        log.info("删除收货地址 id={} accountId={}", id, address.getAccountId());
    }

    @Transactional
    public AddressVO setDefault(Long id) {
        Address address = requireOwn(id);
        addressRepository.clearDefault(address.getAccountId());
        // clearDefault 会绕过持久化上下文，清完再读一次确保拿到未挂默认的实体
        Address refreshed = requireOwn(id);
        refreshed.setIsDefault(true);
        return AddressVO.from(refreshed);
    }

    private Address requireOwn(Long id) {
        return addressRepository.findByIdAndAccountId(id, SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "收货地址不存在"));
    }

    private void apply(Address address, AddressSaveDTO dto) {
        address.setReceiverName(dto.receiverName().trim());
        address.setPhone(dto.phone().trim());
        address.setRegionCode(dto.regionCode());
        address.setRegionText(dto.regionText().trim());
        address.setDetail(dto.detail().trim());
    }
}
