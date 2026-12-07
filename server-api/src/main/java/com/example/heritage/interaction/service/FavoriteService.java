package com.example.heritage.interaction.service;

import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.interaction.dto.FavoriteDTO;
import com.example.heritage.interaction.entity.Favorite;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.repository.FavoriteRepository;
import com.example.heritage.interaction.vo.FavoriteVO;
import com.example.heritage.interaction.vo.InteractionStateVO;
import com.example.heritage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 收藏。
 *
 * <p>重复收藏直接报 40905，不做"存在就静默返回"：静默会让前端的分支永远测不到，
 * 真有并发双击时用户也看不出到底哪一次生效了。前端靠 {@code /state} 决定按钮文案，
 * 正常路径不会撞到这个错。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final InteractionTargetResolver resolver;

    @Transactional
    public FavoriteVO add(FavoriteDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        resolver.ensureVisible(dto.businessType(), dto.businessId());

        favoriteRepository.findByAccountIdAndBusinessTypeAndBusinessId(
                        accountId, dto.businessType(), dto.businessId())
                .ifPresent(exists -> {
                    throw BizException.of(ErrorCode.DUPLICATE_DATA, "已收藏，请勿重复操作");
                });

        Favorite favorite = new Favorite();
        favorite.setAccountId(accountId);
        favorite.setBusinessType(dto.businessType());
        favorite.setBusinessId(dto.businessId());
        favoriteRepository.save(favorite);

        log.info("收藏 account={} type={} target={}", accountId, dto.businessType(), dto.businessId());
        return FavoriteVO.of(favorite,
                resolver.resolve(dto.businessType(), List.of(dto.businessId())).get(dto.businessId()));
    }

    @Transactional
    public void remove(Long id) {
        Long accountId = SecurityUtils.currentAccountId();
        Favorite favorite = favoriteRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "收藏记录不存在"));
        if (!Objects.equals(favorite.getAccountId(), accountId)) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能取消自己的收藏");
        }
        favoriteRepository.delete(favorite);
        log.info("取消收藏 account={} favorite={} type={} target={}",
                accountId, id, favorite.getBusinessType(), favorite.getBusinessId());
    }

    /**
     * 我的收藏。
     *
     * <p>一页之内可能混着六种类型，因此按类型分组各查一次，
     * 而不是每条记录查一次标题 —— 十条记录最多 6 次查询，类型越杂越划算。</p>
     */
    @Transactional(readOnly = true)
    public PageResult<FavoriteVO> myPage(BusinessType businessType, int page, int size) {
        Long accountId = SecurityUtils.currentAccountId();
        Page<Favorite> result = businessType == null
                ? favoriteRepository.findByAccountIdOrderByIdDesc(accountId, PageRequests.of(page, size))
                : favoriteRepository.findByAccountIdAndBusinessTypeOrderByIdDesc(
                accountId, businessType, PageRequests.of(page, size));

        Map<BusinessType, Map<Long, InteractionTargetResolver.TargetInfo>> targets = resolveByType(
                result.getContent());
        List<FavoriteVO> records = result.getContent().stream()
                .map(item -> FavoriteVO.of(item,
                        targets.getOrDefault(item.getBusinessType(), Map.of()).get(item.getBusinessId())))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    @Transactional(readOnly = true)
    public InteractionStateVO state(BusinessType businessType, Long businessId) {
        Long accountId = SecurityUtils.currentAccountId();
        return favoriteRepository.findByAccountIdAndBusinessTypeAndBusinessId(accountId, businessType, businessId)
                .map(item -> InteractionStateVO.of(item.getId()))
                .orElseGet(() -> InteractionStateVO.of(null));
    }

    /** 批量收藏数，供列表页显示角标 */
    @Transactional(readOnly = true)
    public Map<Long, Long> counts(BusinessType businessType, Collection<Long> businessIds) {
        if (businessIds == null || businessIds.isEmpty()) {
            return Map.of();
        }
        if (businessIds.size() > PageRequests.MAX_SIZE) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "一次最多查询 100 个对象的收藏数");
        }
        return resolver.toCountMap(
                favoriteRepository.countGroupByBusinessIds(businessType.name(), businessIds));
    }

    private Map<BusinessType, Map<Long, InteractionTargetResolver.TargetInfo>> resolveByType(
            List<Favorite> favorites) {
        Map<BusinessType, List<Long>> grouped = favorites.stream()
                .collect(Collectors.groupingBy(Favorite::getBusinessType,
                        Collectors.mapping(Favorite::getBusinessId, Collectors.toList())));
        Map<BusinessType, Map<Long, InteractionTargetResolver.TargetInfo>> resolved = new HashMap<>();
        grouped.forEach((type, ids) -> resolved.put(type, resolver.resolve(type, ids)));
        return resolved;
    }
}
