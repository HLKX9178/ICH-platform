package com.example.heritage.interaction.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.interaction.dto.FollowDTO;
import com.example.heritage.interaction.entity.Follow;
import com.example.heritage.interaction.repository.FollowRepository;
import com.example.heritage.interaction.vo.FollowVO;
import com.example.heritage.interaction.vo.InteractionStateVO;
import com.example.heritage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 关注传承人。
 *
 * <p>关注对象用传承人档案 ID 而不是账号 ID：前台从传承人主页拿到的就是档案 ID，
 * 而且档案 ID 才代表"通过审核的传承人"，账号 ID 可能对应一个还没审核通过的申请者。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final InteractionTargetResolver resolver;

    @Transactional
    public FollowVO add(FollowDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        InheritorProfile profile = inheritorProfileRepository.findById(dto.inheritorId())
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "传承人不存在或未通过审核"));

        if (Objects.equals(profile.getAccountId(), accountId)) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "不能关注自己");
        }
        if (followRepository.findByAccountIdAndInheritorId(accountId, dto.inheritorId()).isPresent()) {
            throw BizException.of(ErrorCode.DUPLICATE_DATA, "已关注，请勿重复操作");
        }

        Follow follow = new Follow();
        follow.setAccountId(accountId);
        follow.setInheritorId(dto.inheritorId());
        followRepository.save(follow);

        log.info("关注传承人 account={} inheritor={}", accountId, dto.inheritorId());
        return FollowVO.of(follow, profile);
    }

    @Transactional
    public void remove(Long id) {
        Long accountId = SecurityUtils.currentAccountId();
        Follow follow = followRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "关注记录不存在"));
        if (!Objects.equals(follow.getAccountId(), accountId)) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能取消自己的关注");
        }
        followRepository.delete(follow);
        log.info("取消关注 account={} follow={} inheritor={}", accountId, id, follow.getInheritorId());
    }

    @Transactional(readOnly = true)
    public PageResult<FollowVO> myPage(int page, int size) {
        Long accountId = SecurityUtils.currentAccountId();
        Page<Follow> result = followRepository.findByAccountIdOrderByIdDesc(accountId, PageRequests.of(page, size));

        List<Long> inheritorIds = result.getContent().stream().map(Follow::getInheritorId).distinct().toList();
        Map<Long, InheritorProfile> profiles = inheritorIds.isEmpty()
                ? Map.of()
                : inheritorProfileRepository.findAllById(inheritorIds).stream()
                .collect(Collectors.toMap(InheritorProfile::getId, Function.identity(), (a, b) -> a));

        List<FollowVO> records = result.getContent().stream()
                .map(item -> FollowVO.of(item, profiles.get(item.getInheritorId())))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    @Transactional(readOnly = true)
    public InteractionStateVO state(Long inheritorId) {
        Long accountId = SecurityUtils.currentAccountId();
        return followRepository.findByAccountIdAndInheritorId(accountId, inheritorId)
                .map(item -> InteractionStateVO.of(item.getId()))
                .orElseGet(() -> InteractionStateVO.of(null));
    }

    /** 粉丝数：传承人主页头部展示 */
    @Transactional(readOnly = true)
    public long fansCount(Long inheritorId) {
        return followRepository.countByInheritorId(inheritorId);
    }

    /** 批量粉丝数，供传承人列表显示 */
    @Transactional(readOnly = true)
    public Map<Long, Long> fansCounts(Collection<Long> inheritorIds) {
        if (inheritorIds == null || inheritorIds.isEmpty()) {
            return Map.of();
        }
        if (inheritorIds.size() > PageRequests.MAX_SIZE) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "一次最多查询 100 个传承人的粉丝数");
        }
        return resolver.toCountMap(followRepository.countGroupByInheritorIds(inheritorIds));
    }
}
