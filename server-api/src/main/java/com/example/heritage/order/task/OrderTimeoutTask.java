package com.example.heritage.order.task;

import com.example.heritage.order.enums.OrderStatus;
import com.example.heritage.order.repository.OrderRepository;
import com.example.heritage.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * 订单超时回收：扫描超过支付时限的待支付订单并取消。
 *
 * <p>为什么"只查 ID、逐单处理"：</p>
 * <ul>
 *   <li>一条大事务里批量处理几十单，任何一单失败都要全部回滚，前面的库存回补白做；</li>
 *   <li>逐单调用 {@link OrderService#cancelExpired} 是跨 Bean 调用，每次都是独立事务，
 *       单笔失败不影响其他订单；</li>
 *   <li>候选上限 100，避免积压时一次扫出上千条把连接池占满。</li>
 * </ul>
 *
 * <p>周期由 {@code app.order.sweep-interval-ms} 控制，默认 60 秒；
 * 答辩演示自动取消时把它改成 5000 即可。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    private static final int BATCH_SIZE = 100;

    private final OrderRepository orderRepository;
    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${app.order.sweep-interval-ms:60000}", initialDelay = 30_000)
    public void sweepExpiredOrders() {
        List<Long> candidates = orderRepository.findExpiredIds(
                OrderStatus.PENDING_PAYMENT, Instant.now(), PageRequest.of(0, BATCH_SIZE));
        if (candidates.isEmpty()) {
            return;
        }

        int cancelled = 0;
        for (Long orderId : candidates) {
            try {
                if (orderService.cancelExpired(orderId)) {
                    cancelled++;
                }
            } catch (Exception exception) {
                // 单笔失败不能中断整批：其余订单仍应按时回收
                log.error("超时取消订单失败 id={}", orderId, exception);
            }
        }
        log.info("超时回收扫描：候选 {} 笔，实际取消 {} 笔", candidates.size(), cancelled);
    }
}
