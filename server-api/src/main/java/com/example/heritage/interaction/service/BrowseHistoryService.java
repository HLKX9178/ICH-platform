package com.example.heritage.interaction.service;

import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.interaction.entity.BrowseHistory;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.interaction.repository.BrowseHistoryRepository;
import com.example.heritage.interaction.vo.BrowseHistoryVO;
import com.example.heritage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 浏览记录。
 *
 * <p>写入是幂等的：同一对象重复浏览只刷新时间，不新增行 ——
 * 否则一个用户反复刷同一个详情页就能把表刷爆，而且"最近浏览"列表会被同一个对象占满。</p>
 *
 * <p>不做"记录失败就不影响主流程"的降级：这个接口由前端在详情页加载后单独调用，
 * 失败了最多是历史里少一条，不需要事务传播上的特殊处理。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BrowseHistoryService {

    private final BrowseHistoryRepository browseHistoryRepository;
    private final InteractionTargetResolver resolver;

    @Transactional
    public BrowseHistoryVO record(BusinessType businessType, Long businessId) {
        Long accountId = SecurityUtils.currentAccountId();
        resolver.ensureVisible(businessType, businessId);

        BrowseHistory history = browseHistoryRepository
                .findByAccountIdAndBusinessTypeAndBusinessId(accountId, businessType, businessId)
                .orElseGet(() -> {
                    BrowseHistory created = new BrowseHistory();
                    created.setAccountId(accountId);
                    created.setBusinessType(businessType);
                    created.setBusinessId(businessId);
                    return created;
                });

        // 显式赋时间：没有其它字段变化时 JPA 不会判定为脏数据，
        // 只靠 @LastModifiedDate 有可能跳过 UPDATE
        history.setUpdatedAt(Instant.now());
        browseHistoryRepository.save(history);

        log.debug("记录浏览 account={} type={} target={}", accountId, businessType, businessId);
        return BrowseHistoryVO.of(history,
                resolver.resolve(businessType, List.of(businessId)).get(businessId));
    }

    /**
     * 我的浏览记录，按最近浏览倒序。
     *
     * <p>分页而不是返回全量：浏览记录没有上限，一个人看几百条很正常，
     * 前端也不需要一次拿完。</p>
     */
    @Transactional(readOnly = true)
    public PageResult<BrowseHistoryVO> myPage(BusinessType businessType, int page, int size) {
        Long accountId = SecurityUtils.currentAccountId();
        Page<BrowseHistory> result = businessType == null
                ? browseHistoryRepository.findByAccountIdOrderByUpdatedAtDesc(accountId, PageRequests.of(page, size))
                : browseHistoryRepository.findByAccountIdAndBusinessTypeOrderByUpdatedAtDesc(
                accountId, businessType, PageRequests.of(page, size));

        // 一页可能混着多种类型，按类型分组各查一次标题
        Map<BusinessType, List<Long>> grouped = new HashMap<>();
        result.getContent().forEach(item -> grouped
                .computeIfAbsent(item.getBusinessType(), key -> new ArrayList<>())
                .add(item.getBusinessId()));

        Map<BusinessType, Map<Long, InteractionTargetResolver.TargetInfo>> targets = new HashMap<>();
        grouped.forEach((type, ids) -> targets.put(type, resolver.resolve(type, ids)));

        List<BrowseHistoryVO> records = result.getContent().stream()
                .map(item -> BrowseHistoryVO.of(item,
                        targets.getOrDefault(item.getBusinessType(), Map.of()).get(item.getBusinessId())))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    @Transactional
    public void remove(Long id) {
        Long accountId = SecurityUtils.currentAccountId();
        BrowseHistory history = browseHistoryRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "浏览记录不存在"));
        if (!Objects.equals(history.getAccountId(), accountId)) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能删除自己的浏览记录");
        }
        browseHistoryRepository.delete(history);
    }

    /** 清空：返回删除条数，前端据此显示"已清空 N 条" */
    @Transactional
    public int clear() {
        Long accountId = SecurityUtils.currentAccountId();
        int deleted = browseHistoryRepository.deleteAllByAccountId(accountId);
        log.info("清空浏览记录 account={} deleted={}", accountId, deleted);
        return deleted;
    }
}
