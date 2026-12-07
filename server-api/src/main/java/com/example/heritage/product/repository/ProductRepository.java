package com.example.heritage.product.repository;

import com.example.heritage.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 商品仓储。
 *
 * <p>库存的两个操作都走单条 UPDATE，且都带 {@code clearAutomatically}：</p>
 * <ul>
 *   <li>{@link #decreaseStock} 的 {@code stock >= :qty} 是防超卖的关键——
 *       判断和扣减在同一条语句里完成，不受并发影响；</li>
 *   <li>返回值是影响行数，0 表示库存不足，业务层据此抛 409。</li>
 * </ul>
 *
 * <p>不用 {@code @Version} 乐观锁：版本号会让"同一商品的两次无关修改"互相冲突，
 * 而库存只需要关心"够不够扣"这一件事。</p>
 */
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    /**
     * 扣库存并累加销量。
     *
     * @return 1 扣减成功；0 表示库存不足或商品不存在
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Product p
               set p.stock = p.stock - :qty,
                   p.sales = p.sales + :qty
             where p.id = :id
               and p.stock >= :qty
            """)
    int decreaseStock(@Param("id") Long id, @Param("qty") int qty);

    /**
     * 回补库存并回退销量（取消订单、超时未支付时调用）。
     *
     * <p>销量用 {@code case when} 兜底不为负：历史数据或重复回补都不该让销量变成负数，
     * 那会让前台显示"-1 人已购"。</p>
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Product p
               set p.stock = p.stock + :qty,
                   p.sales = case when p.sales >= :qty then p.sales - :qty else 0 end
             where p.id = :id
            """)
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}
