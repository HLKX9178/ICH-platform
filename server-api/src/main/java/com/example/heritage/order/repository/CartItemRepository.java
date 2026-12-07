package com.example.heritage.order.repository;

import com.example.heritage.order.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByAccountIdOrderByIdDesc(Long accountId);

    Optional<CartItem> findByAccountIdAndProductId(Long accountId, Long productId);

    /** 下单时只接受本次提交的条目，且必须属于当前账号 */
    List<CartItem> findByAccountIdAndIdIn(Long accountId, Collection<Long> ids);

    Optional<CartItem> findByIdAndAccountId(Long id, Long accountId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from CartItem c where c.accountId = :accountId and c.id in :ids")
    int deleteByAccountIdAndIdIn(@Param("accountId") Long accountId, @Param("ids") Collection<Long> ids);
}
