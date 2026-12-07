package com.example.heritage.account.repository;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.common.enums.AuditStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 传承人档案仓储。
 *
 * <p>按账号查是"我的档案"的主路径；批量查用于管理端列表补名字，
 * 避免为了显示一个姓名而逐条查库。</p>
 */
public interface InheritorProfileRepository
        extends JpaRepository<InheritorProfile, Long>, JpaSpecificationExecutor<InheritorProfile> {

    Optional<InheritorProfile> findByAccountId(Long accountId);

    boolean existsByAccountId(Long accountId);

    List<InheritorProfile> findByAccountIdIn(Collection<Long> accountIds);

    Page<InheritorProfile> findByAuditStatus(AuditStatus auditStatus, Pageable pageable);
}
