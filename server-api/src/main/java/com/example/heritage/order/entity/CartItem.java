package com.example.heritage.order.entity;

import com.example.heritage.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 购物车条目。
 *
 * <p>同一账号同一商品只有一条记录（数据库唯一键），重复加入时累加数量——
 * 若允许多条，购物车里会出现两行一模一样的商品，用户无法理解为什么不能合并。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "cart_item")
public class CartItem extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false)
    private Integer quantity;
}
