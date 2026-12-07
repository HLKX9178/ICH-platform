package com.example.heritage.interaction.service;

import com.example.heritage.account.entity.Account;
import com.example.heritage.account.entity.UserProfile;
import com.example.heritage.account.repository.AccountRepository;
import com.example.heritage.account.repository.UserProfileRepository;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.interaction.dto.CommentDTO;
import com.example.heritage.interaction.dto.CommentViolationDTO;
import com.example.heritage.interaction.entity.Comment;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.repository.CommentRepository;
import com.example.heritage.interaction.vo.CommentVO;
import com.example.heritage.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 评论：发表、删除、列表、违规判定。
 *
 * <p>两条规则决定了大部分实现：</p>
 * <ol>
 *   <li><b>只做一级</b>：入参里没有父评论字段，写入时 {@code parentId/rootId} 恒为 null。
 *       二级回复的查询逻辑（父级违规过滤整棵）因此不需要实现；</li>
 *   <li><b>违规不硬删</b>：标记后前台整条过滤，作者与后台仍可见。
 *       这样既满足"前台干净"，又保留了判定痕迹。</li>
 * </ol>
 *
 * <p>没有做发表频率限制：{@code TOO_MANY_REQUESTS} 错误码已就位，
 * 但限流器属于部署层，见交付记录的已知缺口。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final InteractionTargetResolver resolver;

    @Transactional
    public CommentVO add(CommentDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        resolver.ensureCommentable(dto.businessType());
        resolver.ensureVisible(dto.businessType(), dto.businessId());

        String content = dto.content().trim();
        if (!StringUtils.hasText(content)) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "评论内容不能为空");
        }

        Comment comment = new Comment();
        comment.setAccountId(accountId);
        comment.setBusinessType(dto.businessType());
        comment.setBusinessId(dto.businessId());
        comment.setContent(content);
        comment.setViolation(Boolean.FALSE);
        commentRepository.save(comment);

        log.info("新增评论 id={} account={} type={} target={}",
                comment.getId(), accountId, dto.businessType(), dto.businessId());

        return commentVO(comment, currentAuthorName(), currentAuthorAvatar(),
                resolver.titlesOf(dto.businessType(), List.of(dto.businessId())).get(dto.businessId()),
                accountId);
    }

    /**
     * 作者删除自己的评论。
     *
     * <p>硬删而不是打"已删除"标记：评论没有交易或凭证属性，
     * 留一堆"该评论已删除"的空壳只会让列表更难读。</p>
     */
    @Transactional
    public void removeOwn(Long id) {
        Long accountId = SecurityUtils.currentAccountId();
        Comment comment = requireComment(id);
        if (!Objects.equals(comment.getAccountId(), accountId)) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能删除自己的评论");
        }
        commentRepository.delete(comment);
        log.info("删除自己的评论 id={} account={}", id, accountId);
    }

    /** 管理员删除：不做归属校验，但记日志留痕 */
    @Transactional
    public void removeByAdmin(Long id) {
        Comment comment = requireComment(id);
        commentRepository.delete(comment);
        log.info("管理员删除评论 id={} account={} admin={}",
                id, comment.getAccountId(), SecurityUtils.currentAccountId());
    }

    /**
     * 前台评论列表：只返回未违规的。
     *
     * <p>这里不接收 {@code violation} 参数 —— 前台不该有"看违规评论"的入口，
     * 想看就得走后台接口。</p>
     */
    @Transactional(readOnly = true)
    public PageResult<CommentVO> publicPage(BusinessType businessType, Long businessId, int page, int size) {
        Page<Comment> result = commentRepository
                .findByBusinessTypeAndBusinessIdAndViolationFalseOrderByIdDesc(
                        businessType, businessId, PageRequests.of(page, size));
        String businessTitle = resolver.titlesOf(businessType, List.of(businessId)).get(businessId);
        return pageOf(result, businessTitle);
    }

    /** 我的评论：包含自己发的违规评论，前端标注"已被隐藏" */
    @Transactional(readOnly = true)
    public PageResult<CommentVO> myPage(int page, int size) {
        Long accountId = SecurityUtils.currentAccountId();
        Page<Comment> result = commentRepository.findByAccountIdOrderByIdDesc(accountId, PageRequests.of(page, size));

        Map<BusinessType, Map<Long, String>> titles = titlesByType(result.getContent());
        List<CommentVO> records = result.getContent().stream()
                .map(item -> {
                    Account account = accountRepository.findById(item.getAccountId()).orElse(null);
                    UserProfile profile = userProfileRepository.findByAccountId(item.getAccountId()).orElse(null);
                    String title = titles.getOrDefault(item.getBusinessType(), Map.of()).get(item.getBusinessId());
                    return commentVO(item, displayName(profile, account),
                            profile == null ? null : profile.getAvatar(), title, accountId);
                })
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    /**
     * 后台评论列表：动态条件用 Specification。
     *
     * <p>{@code violation} 为 null 表示不筛，这里必须显式判 null：
     * 布尔字段默认值是 false，用"是否为 true"来筛会把 null 和 false 混在一起。</p>
     */
    @Transactional(readOnly = true)
    public PageResult<CommentVO> adminPage(BusinessType businessType, Long businessId, Boolean violation,
                                           int page, int size) {
        Specification<Comment> spec = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessType != null) {
                predicates.add(builder.equal(root.get("businessType"), businessType));
            }
            if (businessId != null) {
                predicates.add(builder.equal(root.get("businessId"), businessId));
            }
            if (violation != null) {
                predicates.add(builder.equal(root.get("violation"), violation));
            }
            return predicates.isEmpty() ? null : builder.and(predicates.toArray(new Predicate[0]));
        };

        Page<Comment> result = commentRepository.findAll(spec, PageRequests.of(page, size));
        Map<BusinessType, Map<Long, String>> titles = titlesByType(result.getContent());
        Long currentAccountId = SecurityUtils.currentAccountId();

        Map<Long, Account> accounts = accountsOf(result.getContent());
        Map<Long, UserProfile> profiles = profilesOf(result.getContent());
        List<CommentVO> records = result.getContent().stream()
                .map(item -> {
                    Account account = accounts.get(item.getAccountId());
                    UserProfile profile = profiles.get(item.getAccountId());
                    String title = titles.getOrDefault(item.getBusinessType(), Map.of()).get(item.getBusinessId());
                    return commentVO(item, displayName(profile, account),
                            profile == null ? null : profile.getAvatar(), title, currentAccountId);
                })
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    /**
     * 判定 / 撤销违规。
     *
     * <p>标记违规必须写原因：后台若干管理员轮班，只留一个 {@code violation=true}
     * 谁也说不清当时为什么判，撤销标记时则把原因一起清掉。</p>
     */
    @Transactional
    public CommentVO markViolation(Long id, CommentViolationDTO dto) {
        Comment comment = requireComment(id);
        if (Boolean.TRUE.equals(dto.violation()) && !StringUtils.hasText(dto.reason())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "标记违规时请填写判定说明");
        }

        comment.setViolation(dto.violation());
        if (Boolean.TRUE.equals(dto.violation())) {
            comment.setViolationReason(dto.reason().trim());
            comment.setViolatedBy(SecurityUtils.currentAccountId());
            comment.setViolatedAt(Instant.now());
        } else {
            comment.setViolationReason(null);
            comment.setViolatedBy(null);
            comment.setViolatedAt(null);
        }

        log.info("评论违规判定 id={} violation={} admin={}", id, dto.violation(), SecurityUtils.currentAccountId());

        Account account = accountRepository.findById(comment.getAccountId()).orElse(null);
        UserProfile profile = userProfileRepository.findByAccountId(comment.getAccountId()).orElse(null);
        String title = resolver.titlesOf(comment.getBusinessType(), List.of(comment.getBusinessId()))
                .get(comment.getBusinessId());
        return commentVO(comment, displayName(profile, account),
                profile == null ? null : profile.getAvatar(), title, comment.getAccountId());
    }

    /** 批量评论数，供列表页显示角标 */
    @Transactional(readOnly = true)
    public Map<Long, Long> counts(BusinessType businessType, Collection<Long> businessIds) {
        if (businessIds == null || businessIds.isEmpty()) {
            return Map.of();
        }
        if (businessIds.size() > PageRequests.MAX_SIZE) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "一次最多查询 100 个对象的评论数");
        }
        return resolver.toCountMap(
                commentRepository.countGroupByBusinessIds(businessType.name(), businessIds));
    }

    // ---------------------------------------------------------------

    private Comment requireComment(Long id) {
        return commentRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "评论不存在"));
    }

    private PageResult<CommentVO> pageOf(Page<Comment> page, String businessTitle) {
        Long currentAccountId = SecurityUtils.currentOrEmpty()
                .map(login -> login.accountId())
                .orElse(null);

        Map<Long, Account> accounts = accountsOf(page.getContent());
        Map<Long, UserProfile> profiles = profilesOf(page.getContent());
        List<CommentVO> records = page.getContent().stream()
                .map(item -> {
                    Account account = accounts.get(item.getAccountId());
                    UserProfile profile = profiles.get(item.getAccountId());
                    return commentVO(item, displayName(profile, account),
                            profile == null ? null : profile.getAvatar(), businessTitle, currentAccountId);
                })
                .toList();
        return PageResult.of(records, page.getTotalElements(), page.getNumber() + 1, page.getSize());
    }

    private CommentVO commentVO(Comment comment, String accountName, String avatar,
                                String businessTitle, Long currentAccountId) {
        return CommentVO.of(comment, accountName, avatar, businessTitle, currentAccountId);
    }

    private Map<BusinessType, Map<Long, String>> titlesByType(List<Comment> comments) {
        Map<BusinessType, List<Long>> grouped = comments.stream()
                .collect(Collectors.groupingBy(Comment::getBusinessType,
                        Collectors.mapping(Comment::getBusinessId, Collectors.toList())));
        Map<BusinessType, Map<Long, String>> titles = new HashMap<>();
        grouped.forEach((type, ids) -> titles.put(type, resolver.titlesOf(type, ids)));
        return titles;
    }

    private Map<Long, Account> accountsOf(List<Comment> comments) {
        List<Long> ids = comments.stream().map(Comment::getAccountId).distinct().toList();
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return accountRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Account::getId, item -> item));
    }

    private Map<Long, UserProfile> profilesOf(List<Comment> comments) {
        List<Long> ids = comments.stream().map(Comment::getAccountId).distinct().toList();
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return userProfileRepository.findByAccountIdIn(ids).stream()
                .collect(Collectors.toMap(UserProfile::getAccountId, item -> item));
    }

    private String displayName(UserProfile profile, Account account) {
        if (profile != null && StringUtils.hasText(profile.getNickname())) {
            return profile.getNickname();
        }
        return account == null ? null : account.getUsername();
    }

    private String currentAuthorName() {
        Long accountId = SecurityUtils.currentAccountId();
        return displayName(userProfileRepository.findByAccountId(accountId).orElse(null),
                accountRepository.findById(accountId).orElse(null));
    }

    private String currentAuthorAvatar() {
        return userProfileRepository.findByAccountId(SecurityUtils.currentAccountId())
                .map(UserProfile::getAvatar)
                .orElse(null);
    }
}
