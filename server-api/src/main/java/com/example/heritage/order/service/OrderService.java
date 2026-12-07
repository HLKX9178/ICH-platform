package com.example.heritage.order.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.config.OrderProperties;
import com.example.heritage.heritage.vo.InheritorBriefVO;
import com.example.heritage.order.dto.OrderCreateDTO;
import com.example.heritage.order.dto.OrderShipDTO;
import com.example.heritage.order.entity.Address;
import com.example.heritage.order.entity.CartItem;
import com.example.heritage.order.entity.Order;
import com.example.heritage.order.entity.OrderItem;
import com.example.heritage.order.enums.OrderStatus;
import com.example.heritage.order.repository.AddressRepository;
import com.example.heritage.order.repository.CartItemRepository;
import com.example.heritage.order.repository.OrderItemRepository;
import com.example.heritage.order.repository.OrderRepository;
import com.example.heritage.order.vo.OrderDetailVO;
import com.example.heritage.order.vo.OrderItemVO;
import com.example.heritage.order.vo.OrderListVO;
import com.example.heritage.product.entity.Product;
import com.example.heritage.product.repository.ProductRepository;
import com.example.heritage.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 订单：下单、支付、取消、发货、收货、超时回收。
 *
 * <p>三件事决定了这个类的写法：</p>
 * <ol>
 *   <li><b>不超卖</b>：库存扣减用"带条件的单条 UPDATE"，影响行数为 0 就是库存不足，
 *       并发下也不需要重试或加锁；</li>
 *   <li><b>状态不跳变</b>：支付、取消、发货、收货都先取行锁再判状态，
 *       否则"取消"与"支付"并发时两边都可能成功；</li>
 *   <li><b>钱由后端算</b>：价格、数量、总额只认库里的值，前端传什么都不采纳。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter ORDER_NO_STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final OrderProperties orderProperties;

    // ---------------------------------------------------------------
    // 下单
    // ---------------------------------------------------------------

    /**
     * 创建订单。
     *
     * <p>校验顺序有意为之：先查"能不能买"（地址、商品状态、库存、是否同一卖家），
     * 再落库扣库存。库存扣减失败会抛异常并回滚全部扣减，
     * 所以多商品订单不会出现"扣了一件、另一件没扣"的中间态。</p>
     */
    @Transactional
    public OrderDetailVO create(OrderCreateDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        Address address = addressRepository.findByIdAndAccountId(dto.addressId(), accountId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "收货地址不存在"));

        List<Long> cartItemIds = dto.cartItemIds().stream().filter(Objects::nonNull).distinct().toList();
        if (cartItemIds.isEmpty()) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "请选择要结算的商品");
        }
        List<CartItem> cartItems = cartItemRepository.findByAccountIdAndIdIn(accountId, cartItemIds);
        if (cartItems.size() != cartItemIds.size()) {
            throw BizException.of(ErrorCode.NOT_FOUND, "部分商品已不在购物车中，请刷新后重试");
        }

        Map<Long, Product> products = productRepository
                .findAllById(cartItems.stream().map(CartItem::getProductId).distinct().toList())
                .stream().collect(Collectors.toMap(Product::getId, product -> product, (a, b) -> a));

        BigDecimal total = BigDecimal.ZERO;
        int itemCount = 0;
        Set<Long> inheritorIds = new LinkedHashSet<>();
        List<OrderItem> items = new ArrayList<>(cartItems.size());

        for (CartItem cartItem : cartItems) {
            Product product = products.get(cartItem.getProductId());
            if (product == null) {
                throw BizException.of(ErrorCode.NOT_FOUND, "商品已下架，请刷新购物车");
            }
            if (product.getAuditStatus() != AuditStatus.PASSED || !Boolean.TRUE.equals(product.getOnShelf())) {
                throw BizException.of(ErrorCode.STATE_CONFLICT, "商品「" + product.getName() + "」已下架");
            }
            if (product.getStock() < cartItem.getQuantity()) {
                throw BizException.of(ErrorCode.STOCK_NOT_ENOUGH,
                        "商品「" + product.getName() + "」库存不足，仅剩 " + product.getStock() + " 件");
            }
            inheritorIds.add(product.getInheritorId());

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(subtotal);
            itemCount += cartItem.getQuantity();

            OrderItem item = new OrderItem();
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setProductCover(product.getCover());
            item.setPrice(product.getPrice());
            item.setQuantity(cartItem.getQuantity());
            item.setSubtotal(subtotal);
            items.add(item);
        }

        // 一个订单只有一个发货方：跨传承人时让用户分开下单，比"部分发货"的状态机简单得多
        if (inheritorIds.size() > 1) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "不同传承人的商品请分开下单");
        }

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setAccountId(accountId);
        order.setInheritorId(inheritorIds.iterator().next());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        order.setItemCount(itemCount);
        order.setReceiverName(address.getReceiverName());
        order.setReceiverPhone(address.getPhone());
        order.setRegionText(address.getRegionText());
        order.setReceiverAddress(address.getDetail());
        order.setRemark(dto.remark());
        order.setExpireAt(Instant.now().plusSeconds(orderProperties.timeoutMinutes() * 60L));
        orderRepository.save(order);

        for (OrderItem item : items) {
            item.setOrderId(order.getId());
            // 真正的防超卖点：条件 UPDATE，影响行数为 0 说明库存被别的订单抢走了
            int affected = productRepository.decreaseStock(item.getProductId(), item.getQuantity());
            if (affected == 0) {
                throw BizException.of(ErrorCode.STOCK_NOT_ENOUGH,
                        "商品「" + item.getProductName() + "」库存不足，请调整数量");
            }
        }
        orderItemRepository.saveAll(items);

        cartItemRepository.deleteByAccountIdAndIdIn(accountId, cartItemIds);
        log.info("创建订单 no={} accountId={} inheritorId={} 金额={} 件数={}",
                order.getOrderNo(), accountId, order.getInheritorId(), order.getTotalAmount(), itemCount);
        return assemble(order);
    }

    // ---------------------------------------------------------------
    // 买家侧
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<OrderListVO> myPage(OrderStatus status, int page, int size) {
        Long accountId = SecurityUtils.currentAccountId();
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("accountId"), accountId));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size);
    }

    @Transactional(readOnly = true)
    public OrderDetailVO myDetail(Long id) {
        Order order = requireOrder(id);
        if (!Objects.equals(order.getAccountId(), SecurityUtils.currentAccountId())) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能查看自己的订单");
        }
        return assemble(order);
    }

    /**
     * 模拟支付。
     *
     * <p>没有接真实支付网关，直接把状态置为已支付。两处判断保留：状态必须待支付、
     * 且未过期——否则用户可以在"已超时但定时任务还没扫到"的窗口里付掉一单。</p>
     */
    @Transactional
    public OrderDetailVO pay(Long id) {
        Order order = requireLockedOrder(id);
        requireBuyer(order);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "订单当前状态（" + order.getStatus().getLabel() + "）不能支付");
        }
        if (order.getExpireAt().isBefore(Instant.now())) {
            // 不在支付里顺手取消：回滚会把取消一起回滚掉，交给定时任务处理更可靠
            throw BizException.of(ErrorCode.STATE_CONFLICT, "订单已超过支付时限，请重新下单");
        }
        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(Instant.now());
        log.info("订单支付 no={} 金额={}", order.getOrderNo(), order.getTotalAmount());
        return assemble(order);
    }

    /**
     * 买家取消。
     *
     * <p>只有待支付能取消：已支付要退款才能取消，而本期不做退款。
     * 取消后回补库存与销量，商品立刻可被其他人购买。</p>
     */
    @Transactional
    public OrderDetailVO cancel(Long id) {
        Order order = requireLockedOrder(id);
        requireBuyer(order);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "只能取消待支付的订单");
        }
        cancelInternal(order, "用户取消");
        return assemble(order);
    }

    @Transactional
    public OrderDetailVO confirm(Long id) {
        Order order = requireLockedOrder(id);
        requireBuyer(order);
        if (order.getStatus() != OrderStatus.SHIPPED) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "只有已发货的订单可以确认收货");
        }
        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(Instant.now());
        return assemble(order);
    }

    // ---------------------------------------------------------------
    // 卖家侧
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<OrderListVO> sellerPage(OrderStatus status, int page, int size) {
        Long inheritorId = myProfile().getId();
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("inheritorId"), inheritorId));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size);
    }

    @Transactional(readOnly = true)
    public OrderDetailVO sellerDetail(Long id) {
        Order order = requireOrder(id);
        requireSeller(order);
        return assemble(order);
    }

    /**
     * 发货。
     *
     * <p>只能对已支付订单发货；运单号可空（不接物流接口）。
     * 卖家只能操作"卖给自己商品"的订单——订单本身就带 {@code inheritorId}，
     * 所以这个判断是精确的，不需要再去比对明细。</p>
     */
    @Transactional
    public OrderDetailVO ship(Long id, OrderShipDTO dto) {
        Order order = requireLockedOrder(id);
        requireSeller(order);
        if (order.getStatus() != OrderStatus.PAID) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "只有已支付的订单可以发货");
        }
        order.setStatus(OrderStatus.SHIPPED);
        order.setShippedAt(Instant.now());
        if (StringUtils.hasText(dto.trackingNo())) {
            order.setTrackingNo(dto.trackingNo().trim());
        }
        log.info("订单发货 no={} 运单号={}", order.getOrderNo(), order.getTrackingNo());
        return assemble(order);
    }

    // ---------------------------------------------------------------
    // 后台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<OrderListVO> adminPage(OrderStatus status, String keyword, int page, int size) {
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("orderNo")),
                        "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size);
    }

    @Transactional(readOnly = true)
    public OrderDetailVO adminDetail(Long id) {
        return assemble(requireOrder(id));
    }

    // ---------------------------------------------------------------
    // 超时回收（供定时任务逐单调用，每个订单一个独立事务）
    // ---------------------------------------------------------------

    @Transactional
    public boolean cancelExpired(Long id) {
        Order order = requireLockedOrder(id);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || !order.getExpireAt().isBefore(Instant.now())) {
            // 扫描与处理之间有窗口，订单可能已经支付，这里直接跳过
            return false;
        }
        cancelInternal(order, "超时未支付");
        log.info("订单超时自动取消 no={}", order.getOrderNo());
        return true;
    }

    // ---------------------------------------------------------------
    // 内部
    // ---------------------------------------------------------------

    private void cancelInternal(Order order, String reason) {
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        order.setCancelReason(reason);
        for (OrderItem item : orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())) {
            productRepository.restoreStock(item.getProductId(), item.getQuantity());
        }
    }

    private Order requireOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "订单不存在"));
    }

    private Order requireLockedOrder(Long id) {
        return orderRepository.findWithLockById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "订单不存在"));
    }

    private void requireBuyer(Order order) {
        if (!Objects.equals(order.getAccountId(), SecurityUtils.currentAccountId())) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能操作自己的订单");
        }
    }

    private void requireSeller(Order order) {
        if (!Objects.equals(order.getInheritorId(), myProfile().getId())) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能操作自己的订单");
        }
    }

    private InheritorProfile myProfile() {
        return inheritorProfileRepository.findByAccountId(SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "尚未提交传承人入驻申请"));
    }

    /** 订单号：ORD + 毫秒级时间戳 + 3 位随机数，唯一键兜底 */
    private String generateOrderNo() {
        String stamp = LocalDateTime.now(ZONE).format(ORDER_NO_STAMP);
        return "ORD" + stamp + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private PageResult<OrderListVO> pageOf(Specification<Order> spec, int page, int size) {
        Page<Order> result = orderRepository.findAll(spec,
                PageRequests.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        List<Order> orders = result.getContent();
        if (orders.isEmpty()) {
            return PageResult.of(List.of(), result.getTotalElements(), result.getNumber() + 1, result.getSize());
        }

        List<Long> orderIds = orders.stream().map(Order::getId).toList();
        // 每单取第一条明细当"买了什么"的摘要，一次批量查完，避免逐单查询
        Map<Long, OrderItem> firstItems = new HashMap<>();
        for (OrderItem item : orderItemRepository.findByOrderIdInOrderByIdAsc(orderIds)) {
            firstItems.putIfAbsent(item.getOrderId(), item);
        }
        Map<Long, String> inheritorNames = loadInheritorNames(orders.stream()
                .map(Order::getInheritorId).distinct().toList());

        List<OrderListVO> records = orders.stream()
                .map(order -> {
                    OrderItem first = firstItems.get(order.getId());
                    return OrderListVO.of(order, inheritorNames.get(order.getInheritorId()),
                            first == null ? null : first.getProductName(),
                            first == null ? null : first.getProductCover());
                })
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    private OrderDetailVO assemble(Order order) {
        List<OrderItemVO> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())
                .stream().map(OrderItemVO::from).toList();
        InheritorBriefVO inheritor = inheritorProfileRepository.findById(order.getInheritorId())
                .map(InheritorBriefVO::from).orElse(null);
        return OrderDetailVO.of(order, inheritor, items);
    }

    private Map<Long, String> loadInheritorNames(List<Long> inheritorIds) {
        if (inheritorIds.isEmpty()) {
            return new HashMap<>();
        }
        return inheritorProfileRepository.findAllById(inheritorIds).stream()
                .collect(Collectors.toMap(InheritorProfile::getId, InheritorProfile::getRealName,
                        (a, b) -> a));
    }
}
