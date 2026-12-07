package com.example.heritage.account.repository;

import com.example.heritage.account.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

/**
 * 账号仓储。
 *
 * <p>登录按用户名查；调用方必须自行把"查不到"和"密码错"归并成同一个错误码，
 * 否则会泄漏"该用户名是否存在"。</p>
 *
 * <p>后台账号列表的条件不固定（关键字、角色、状态可任意组合），
 * 用 {@link JpaSpecificationExecutor} 动态拼条件，而不是写 8 个派生方法。</p>
 */
public interface AccountRepository extends JpaRepository<Account, Long>, JpaSpecificationExecutor<Account> {

    Optional<Account> findByUsername(String username);

    boolean existsByUsername(String username);
}
