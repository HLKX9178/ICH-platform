package com.example.heritage.account.service;

import com.example.heritage.account.dto.AccountStatusDTO;
import com.example.heritage.account.dto.AdminResetPasswordDTO;
import com.example.heritage.account.entity.Account;
import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.entity.UserProfile;
import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.account.enums.AccountStatus;
import com.example.heritage.account.repository.AccountRepository;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.account.repository.UserProfileRepository;
import com.example.heritage.account.vo.AccountListVO;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台账号管理：列表、启用禁用、重置密码。
 *
 * <p>列表刻意用"两次查询 + 内存组装"：先分页取账号，再用一次 IN 查询补昵称/姓名。
 * 若改用关联映射，Hibernate 会为每行发一条 SQL，10 条数据就是 10 次往返。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAccountService {

    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final AccountTokenService accountTokenService;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public PageResult<AccountListVO> page(String keyword, AccountRole role, AccountStatus status,
                                          int page, int size) {
        Specification<Account> spec = buildSpec(keyword, role, status);
        // 后台列表按创建时间倒序：新注册的账号要先看到
        Page<Account> accounts = accountRepository.findAll(spec,
                PageRequests.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<Long> accountIds = accounts.getContent().stream().map(Account::getId).toList();
        Map<Long, String> displayNames = loadDisplayNames(accountIds);

        List<AccountListVO> records = accounts.getContent().stream()
                .map(account -> AccountListVO.of(account,
                        displayNames.getOrDefault(account.getId(), account.getUsername())))
                .toList();
        return PageResult.of(records, accounts.getTotalElements(), accounts.getNumber() + 1, accounts.getSize());
    }

    /**
     * 启用 / 禁用。
     *
     * <p>两处保护：不允许禁用自己（否则管理员会把自己锁在门外，且没有后门可救）；
     * 禁用时立即吊销该账号全部刷新令牌。</p>
     */
    @Transactional
    public void changeStatus(Long accountId, AccountStatusDTO dto) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "账号不存在"));

        if (dto.status() == AccountStatus.DISABLED && accountId.equals(SecurityUtils.currentAccountId())) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "不能禁用自己的账号");
        }
        if (account.getStatus() == dto.status()) {
            return;
        }

        account.setStatus(dto.status());
        if (dto.status() == AccountStatus.DISABLED) {
            int revoked = accountTokenService.revokeAll(accountId);
            log.info("禁用账号 accountId={} 已吊销令牌数={}", accountId, revoked);
        } else {
            log.info("启用账号 accountId={}", accountId);
        }
    }

    @Transactional
    public void resetPassword(Long accountId, AdminResetPasswordDTO dto) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "账号不存在"));

        account.setPasswordHash(passwordEncoder.encode(dto.newPassword()));
        int revoked = accountTokenService.revokeAll(accountId);
        log.info("管理员重置密码 accountId={} 已吊销令牌数={}", accountId, revoked);
    }

    private Specification<Account> buildSpec(String keyword, AccountRole role, AccountStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("username")), like));
            }
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * 一次查询补齐展示名：普通用户取昵称，传承人取真实姓名。
     */
    private Map<Long, String> loadDisplayNames(List<Long> accountIds) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> nicknames = userProfileRepository.findByAccountIdIn(accountIds).stream()
                .filter(profile -> StringUtils.hasText(profile.getNickname()))
                .collect(Collectors.toMap(UserProfile::getAccountId, UserProfile::getNickname,
                        (left, right) -> left, HashMap::new));

        Map<Long, String> realNames = inheritorProfileRepository.findByAccountIdIn(accountIds).stream()
                .collect(Collectors.toMap(InheritorProfile::getAccountId, InheritorProfile::getRealName,
                        (left, right) -> left, HashMap::new));

        Map<Long, String> result = new HashMap<>();
        for (Long accountId : accountIds) {
            String displayName = pickDisplayName(nicknames.get(accountId), realNames.get(accountId));
            if (displayName != null) {
                result.put(accountId, displayName);
            }
        }
        return result;
    }

    private String pickDisplayName(String nickname, String realName) {
        if (StringUtils.hasText(nickname)) {
            return nickname;
        }
        return StringUtils.hasText(realName) ? realName : null;
    }
}
