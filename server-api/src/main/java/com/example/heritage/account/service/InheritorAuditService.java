package com.example.heritage.account.service;

import com.example.heritage.account.dto.InheritorAuditDTO;
import com.example.heritage.account.entity.Account;
import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.AccountRepository;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.account.vo.AdminInheritorVO;
import com.example.heritage.common.enums.AuditStatus;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 传承人入驻审核。
 *
 * <p>审核同意后不需要改账号角色：入驻时角色已经是 INHERITOR，
 * 区别只在档案的 {@code auditStatus}——前台只展示 PASSED 的档案。
 * 这样"角色"与"是否通过审核"是两件事，不会出现"角色对了但资料还没审"的中间态混乱。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InheritorAuditService {

    private final InheritorProfileRepository inheritorProfileRepository;
    private final AccountRepository accountRepository;

    @Transactional(readOnly = true)
    public PageResult<AdminInheritorVO> page(AuditStatus auditStatus, String keyword, int page, int size) {
        Specification<InheritorProfile> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (auditStatus != null) {
                predicates.add(cb.equal(root.get("auditStatus"), auditStatus));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("realName")),
                        "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<InheritorProfile> result = inheritorProfileRepository.findAll(spec,
                PageRequests.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt")));

        Map<Long, String> usernames = loadUsernames(result.getContent().stream()
                .map(InheritorProfile::getAccountId).distinct().toList());

        List<AdminInheritorVO> records = result.getContent().stream()
                .map(profile -> AdminInheritorVO.of(profile,
                        usernames.getOrDefault(profile.getAccountId(), "已注销")))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    /**
     * 审核。
     *
     * <p>允许对已通过的档案重新审核（人工纠错），但驳回必须给理由：
     * 没有理由的驳回，用户只能靠猜。</p>
     */
    @Transactional
    public void audit(Long profileId, InheritorAuditDTO dto) {
        if (dto.auditStatus() == AuditStatus.PENDING) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "审核结论只能是 PASSED 或 REJECTED");
        }
        if (dto.auditStatus() == AuditStatus.REJECTED && !StringUtils.hasText(dto.reviewComment())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "驳回时必须填写审核意见");
        }

        InheritorProfile profile = inheritorProfileRepository.findById(profileId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "传承人档案不存在"));

        Long reviewerId = SecurityUtils.currentAccountId();
        profile.setAuditStatus(dto.auditStatus());
        profile.setReviewerId(reviewerId);
        profile.setReviewedAt(Instant.now());
        profile.setReviewComment(dto.auditStatus() == AuditStatus.REJECTED ? dto.reviewComment() : null);

        log.info("审核传承人档案 profileId={} 结论={} 审核人={}", profileId, dto.auditStatus(), reviewerId);
    }

    private Map<Long, String> loadUsernames(List<Long> accountIds) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> usernames = new HashMap<>();
        for (Account account : accountRepository.findAllById(accountIds)) {
            usernames.put(account.getId(), account.getUsername());
        }
        return usernames;
    }
}
