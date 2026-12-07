package com.example.heritage.interaction.repository;

import com.example.heritage.interaction.entity.BrowseHistory;
import com.example.heritage.interaction.enums.BusinessType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BrowseHistoryRepository extends JpaRepository<BrowseHistory, Long> {

    Optional<BrowseHistory> findByAccountIdAndBusinessTypeAndBusinessId(Long accountId, BusinessType businessType,
                                                                       Long businessId);

    Page<BrowseHistory> findByAccountIdOrderByUpdatedAtDesc(Long accountId, Pageable pageable);

    Page<BrowseHistory> findByAccountIdAndBusinessTypeOrderByUpdatedAtDesc(Long accountId, BusinessType businessType,
                                                                          Pageable pageable);

    /**
     * 清空用一条 delete 而不是先查再逐条删：
     * 浏览记录是纯低价值数据，没有需要触发监听器或级联的业务含义。
     */
    @Modifying
    @Query("delete from BrowseHistory b where b.accountId = :accountId")
    int deleteAllByAccountId(@Param("accountId") Long accountId);
}
