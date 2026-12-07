package com.example.heritage.interaction.repository;

import com.example.heritage.interaction.entity.Favorite;
import com.example.heritage.interaction.enums.BusinessType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    Optional<Favorite> findByAccountIdAndBusinessTypeAndBusinessId(Long accountId, BusinessType businessType,
                                                                  Long businessId);

    Page<Favorite> findByAccountIdOrderByIdDesc(Long accountId, Pageable pageable);

    Page<Favorite> findByAccountIdAndBusinessTypeOrderByIdDesc(Long accountId, BusinessType businessType,
                                                               Pageable pageable);

    long countByBusinessTypeAndBusinessId(BusinessType businessType, Long businessId);

    /**
     * 列表页的批量收藏数：一次 group by 拿完，避免每条记录一次 count。
     * 用 native 是为了让 {@code in} 走索引时不受 JPA 生成的 SQL 影响，
     * 同时也免去给"<id, count>"建投影接口。
     */
    @Query(value = """
            select business_id, count(*)
            from favorite
            where business_type = :type and business_id in (:ids)
            group by business_id
            """, nativeQuery = true)
    List<Object[]> countGroupByBusinessIds(@Param("type") String type, @Param("ids") Collection<Long> ids);
}
