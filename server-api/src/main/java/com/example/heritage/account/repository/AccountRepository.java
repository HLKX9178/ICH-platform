package com.example.heritage.account.repository;

import com.example.heritage.account.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 账号仓储。
 *
 * <p>登录按用户名查；调用方必须自行把"查不到"和"密码错"归并成同一个错误码，
 * 否则会泄漏"该用户名是否存在"。</p>
 */
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByUsername(String username);

    boolean existsByUsername(String username);
}
