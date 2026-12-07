package com.example.heritage.order.repository;

import com.example.heritage.order.entity.Order;
import com.example.heritage.order.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 订单仓储。
 *
 * <p>状态变更类操作（支付、取消、发货、确认收货）统一用 {@link #findWithLockById}
 * 加行锁：这些动作都是"先判断状态再改"，不加锁时两个并发请求可能都读到
 * {@code PENDING_PAYMENT}，于是取消与支付同时成功，库存被回补却又收了钱。</p>
 */
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findWithLockById(@Param("id") Long id);

    /**
     * 找出已超时未支付的订单 ID。
     *
     * <p>只取 ID 不取实体：定时任务拿到 ID 后逐单开事务处理，
     * 一次性把几百个实体的关联都加载进来没有意义，还会让任务事务变得很长。</p>
     */
    @Query("""
            select o.id from Order o
             where o.status = :status
               and o.expireAt < :now
             order by o.id
            """)
    List<Long> findExpiredIds(@Param("status") OrderStatus status,
                              @Param("now") Instant now,
                              Pageable pageable);
}
