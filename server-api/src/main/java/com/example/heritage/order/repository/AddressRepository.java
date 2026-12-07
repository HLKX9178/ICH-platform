package com.example.heritage.order.repository;

import com.example.heritage.order.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByAccountIdOrderByIsDefaultDescIdDesc(Long accountId);

    Optional<Address> findByIdAndAccountId(Long id, Long accountId);

    /**
     * 清掉该账号所有默认标记。
     *
     * <p>部分唯一索引只允许一条 {@code is_default = true}，所以设默认必须"先清后设"。
     * 用单条 UPDATE 清空，而不是查出来逐条改：地址数量有限，但单条语句更容易保证顺序。</p>
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Address a set a.isDefault = false where a.accountId = :accountId and a.isDefault = true")
    int clearDefault(@Param("accountId") Long accountId);
}
