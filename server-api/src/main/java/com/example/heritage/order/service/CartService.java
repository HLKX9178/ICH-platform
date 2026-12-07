package com.example.heritage.order.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.order.dto.CartAddDTO;
import com.example.heritage.order.dto.CartQuantityDTO;
import com.example.heritage.order.entity.CartItem;
import com.example.heritage.order.repository.CartItemRepository;
import com.example.heritage.order.vo.CartItemVO;
import com.example.heritage.product.entity.Product;
import com.example.heritage.product.repository.ProductRepository;
import com.example.heritage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 购物车。
 *
 * <p>购物车返回的是商品的**实时**状态，不是加入时的快照：价格、库存、上下架都可能变。
 * 失效条目仍然返回，用 {@code valid/invalidReason} 标出，而不是悄悄过滤掉。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private static final int MAX_QUANTITY = 99;

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final InheritorProfileRepository inheritorProfileRepository;

    /**
     * 我的购物车。
     *
     * <p>两次批量查询（商品、作者名）就够了，不随条目数增加 SQL 条数。</p>
     */
    @Transactional(readOnly = true)
    public List<CartItemVO> list() {
        Long accountId = SecurityUtils.currentAccountId();
        List<CartItem> items = cartItemRepository.findByAccountIdOrderByIdDesc(accountId);
        if (items.isEmpty()) {
            return List.of();
        }

        Map<Long, Product> products = productRepository.findAllById(items.stream()
                        .map(CartItem::getProductId).distinct().toList())
                .stream().collect(Collectors.toMap(Product::getId, product -> product, (a, b) -> a));

        Map<Long, String> inheritorNames = loadInheritorNames(products.values().stream()
                .map(Product::getInheritorId).distinct().toList());

        List<CartItemVO> result = new ArrayList<>(items.size());
        for (CartItem item : items) {
            result.add(toVO(item, products.get(item.getProductId()), inheritorNames));
        }
        return result;
    }

    /**
     * 加入购物车。
     *
     * <p>同一商品重复加入时累加数量，并与库存比对：直接累加会出现"购物车里 8 件、
     * 库存只有 3 件"，用户要等到结算才知道买不了。</p>
     */
    @Transactional
    public CartItemVO add(CartAddDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        Product product = requireSellableProduct(dto.productId());

        CartItem item = cartItemRepository.findByAccountIdAndProductId(accountId, dto.productId())
                .orElse(null);
        int targetQuantity = dto.quantity();
        if (item == null) {
            item = new CartItem();
            item.setAccountId(accountId);
            item.setProductId(dto.productId());
        } else {
            targetQuantity = item.getQuantity() + dto.quantity();
        }
        if (targetQuantity > MAX_QUANTITY) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "同一商品最多购买 " + MAX_QUANTITY + " 件");
        }
        if (product.getStock() < targetQuantity) {
            throw BizException.of(ErrorCode.STOCK_NOT_ENOUGH,
                    "库存不足，当前仅剩 " + product.getStock() + " 件");
        }

        item.setQuantity(targetQuantity);
        cartItemRepository.save(item);
        return toVO(item, product, loadInheritorNames(List.of(product.getInheritorId())));
    }

    @Transactional
    public CartItemVO updateQuantity(Long id, CartQuantityDTO dto) {
        CartItem item = requireOwn(id);
        Product product = requireSellableProduct(item.getProductId());
        if (product.getStock() < dto.quantity()) {
            throw BizException.of(ErrorCode.STOCK_NOT_ENOUGH,
                    "库存不足，当前仅剩 " + product.getStock() + " 件");
        }
        item.setQuantity(dto.quantity());
        return toVO(item, product, loadInheritorNames(List.of(product.getInheritorId())));
    }

    @Transactional
    public void remove(Long id) {
        CartItem item = requireOwn(id);
        cartItemRepository.delete(item);
    }

    // ---------------------------------------------------------------

    private CartItem requireOwn(Long id) {
        return cartItemRepository.findByIdAndAccountId(id, SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "购物车条目不存在"));
    }

    /** 只有"已通过审核且已上架"的商品能进购物车，与前台可见条件保持一致 */
    private Product requireSellableProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "商品不存在"));
        if (product.getAuditStatus() != AuditStatus.PASSED) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "商品尚未通过审核");
        }
        if (!Boolean.TRUE.equals(product.getOnShelf())) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "商品已下架");
        }
        return product;
    }

    private CartItemVO toVO(CartItem item, Product product, Map<Long, String> inheritorNames) {
        if (product == null) {
            return new CartItemVO(item.getId(), item.getProductId(), "商品已删除", null,
                    null, 0, item.getQuantity(), null, null, null, null, null,
                    false, "商品已删除");
        }

        String invalidReason = resolveInvalidReason(product, item.getQuantity());
        BigDecimal subtotal = product.getPrice() == null ? null
                : product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                .setScale(2, RoundingMode.HALF_UP);

        return new CartItemVO(item.getId(), item.getProductId(), product.getName(), product.getCover(),
                product.getPrice(), product.getStock(), item.getQuantity(), subtotal,
                product.getInheritorId(), inheritorNames.get(product.getInheritorId()),
                product.getAuditStatus(), product.getOnShelf(), invalidReason == null, invalidReason);
    }

    private String resolveInvalidReason(Product product, int quantity) {
        if (product.getAuditStatus() != AuditStatus.PASSED) {
            return "商品未通过审核";
        }
        if (!Boolean.TRUE.equals(product.getOnShelf())) {
            return "商品已下架";
        }
        if (product.getStock() <= 0) {
            return "已售罄";
        }
        if (product.getStock() < quantity) {
            return "库存不足，仅剩 " + product.getStock() + " 件";
        }
        return null;
    }

    private Map<Long, String> loadInheritorNames(List<Long> inheritorIds) {
        if (inheritorIds.isEmpty()) {
            return new HashMap<>();
        }
        return inheritorProfileRepository.findAllById(inheritorIds.stream().filter(Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(InheritorProfile::getId,
                        InheritorProfile::getRealName, (a, b) -> a));
    }
}
