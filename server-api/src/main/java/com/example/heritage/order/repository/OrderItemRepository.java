package com.example.heritage.order.repository;

import com.example.heritage.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);

    /** 批量取明细，用于订单列表显示"第一件商品"的封面与名称，避免逐单查询 */
    List<OrderItem> findByOrderIdInOrderByIdAsc(Collection<Long> orderIds);

    /** 删除商品前的守卫：有订单记录就不允许删，改为下架 */
    boolean existsByProductId(Long productId);
}
