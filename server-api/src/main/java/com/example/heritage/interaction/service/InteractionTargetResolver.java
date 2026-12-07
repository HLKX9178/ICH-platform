package com.example.heritage.interaction.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.content.entity.Activity;
import com.example.heritage.content.entity.Article;
import com.example.heritage.content.repository.ActivityRepository;
import com.example.heritage.content.repository.ArticleRepository;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.interaction.enums.BusinessType;
import com.example.heritage.product.entity.Product;
import com.example.heritage.product.repository.ProductRepository;
import com.example.heritage.work.entity.Work;
import com.example.heritage.work.repository.WorkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 互动对象的解析器：把 (businessType, businessId) 翻译成"是否可见 + 标题 + 封面"。
 *
 * <p>为什么单独抽一个组件：收藏、评论、浏览记录三个服务都要回答同一个问题
 * ——"这个 ID 现在还算公开内容吗"。写三遍就会出现三套不一致的可见性判断，
 * 比如某天项目改成审核制，只改了两处。</p>
 *
 * <p>批量方法按类型分组查，一次一类，不做 N+1。</p>
 */
@Component
@RequiredArgsConstructor
public class InteractionTargetResolver {

    private final HeritageProjectRepository projectRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final WorkRepository workRepository;
    private final ArticleRepository articleRepository;
    private final ActivityRepository activityRepository;
    private final ProductRepository productRepository;

    /** 解析结果；{@code available=false} 表示目标已删除或已下架，标题与封面为 null */
    public record TargetInfo(Long id, String title, String cover, boolean available) {

        static TargetInfo missing(Long id) {
            return new TargetInfo(id, null, null, false);
        }
    }

    /**
     * 写入互动前校验目标：不存在或不可见都按 404 处理。
     *
     * <p>不用 403：对前台用户来说"这条内容没了"和"你没权限看"没有区别，
     * 分开返回反而暴露了草稿内容的存在。</p>
     */
    public void ensureVisible(BusinessType type, Long businessId) {
        boolean visible = switch (type) {
            case PROJECT -> projectRepository.findById(businessId)
                    .map(item -> item.getPublishStatus() == PublishStatus.PUBLISHED)
                    .orElse(false);
            case INHERITOR -> inheritorProfileRepository.findById(businessId)
                    .map(item -> item.getAuditStatus() == AuditStatus.PASSED)
                    .orElse(false);
            case WORK -> workRepository.findById(businessId)
                    .map(item -> item.getAuditStatus() == AuditStatus.PASSED)
                    .orElse(false);
            case ARTICLE -> articleRepository.findById(businessId)
                    .map(item -> item.getPublishStatus() == PublishStatus.PUBLISHED)
                    .orElse(false);
            case ACTIVITY -> activityRepository.findById(businessId)
                    .map(item -> item.getAuditStatus() == AuditStatus.PASSED)
                    .orElse(false);
            case PRODUCT -> productRepository.findById(businessId)
                    .map(item -> item.getAuditStatus() == AuditStatus.PASSED
                            && Boolean.TRUE.equals(item.getOnShelf()))
                    .orElse(false);
        };
        if (!visible) {
            throw BizException.of(ErrorCode.NOT_FOUND, type.label() + "不存在或已下架");
        }
    }

    /**
     * 评论前的第二道校验：类型本身是否允许评论。
     *
     * <p>放在这里而不是 DTO 上，是因为枚举的注释也要跟着说清原因；
     * 400 而不是 403 —— 这是请求参数的业务类型不合法。</p>
     */
    public void ensureCommentable(BusinessType type) {
        if (!type.commentEnabled()) {
            throw BizException.of(ErrorCode.PARAM_INVALID, type.label() + "不支持评论");
        }
    }

    /**
     * 批量解析，用于列表展示。
     *
     * <p>返回的 Map 一定包含请求里的每一个 ID：查不到的补成
     * {@code available=false}，前端统一显示"内容已下架"，不用判空。</p>
     */
    public Map<Long, TargetInfo> resolve(BusinessType type, Collection<Long> ids) {
        List<Long> distinct = ids.stream().distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }

        Map<Long, TargetInfo> result = new HashMap<>(distinct.size());
        switch (type) {
            case PROJECT -> projectRepository.findAllById(distinct).forEach(item ->
                    result.put(item.getId(), new TargetInfo(item.getId(), item.getName(), item.getCover(),
                            item.getPublishStatus() == PublishStatus.PUBLISHED)));
            case INHERITOR -> inheritorProfileRepository.findAllById(distinct).forEach(item ->
                    result.put(item.getId(), new TargetInfo(item.getId(), item.getRealName(), item.getAvatar(),
                            item.getAuditStatus() == AuditStatus.PASSED)));
            case WORK -> workRepository.findAllById(distinct).forEach(item ->
                    result.put(item.getId(), new TargetInfo(item.getId(), item.getTitle(), item.getCover(),
                            item.getAuditStatus() == AuditStatus.PASSED)));
            case ARTICLE -> articleRepository.findAllById(distinct).forEach(item ->
                    result.put(item.getId(), new TargetInfo(item.getId(), item.getTitle(), item.getCover(),
                            item.getPublishStatus() == PublishStatus.PUBLISHED)));
            case ACTIVITY -> activityRepository.findAllById(distinct).forEach(item ->
                    result.put(item.getId(), new TargetInfo(item.getId(), item.getTitle(), item.getCover(),
                            item.getAuditStatus() == AuditStatus.PASSED)));
            case PRODUCT -> productRepository.findAllById(distinct).forEach(item ->
                    result.put(item.getId(), new TargetInfo(item.getId(), item.getName(), item.getCover(),
                            item.getAuditStatus() == AuditStatus.PASSED && Boolean.TRUE.equals(item.getOnShelf()))));
        }

        for (Long id : distinct) {
            result.computeIfAbsent(id, TargetInfo::missing);
        }
        return result;
    }

    /**
     * 批量计数：把 native 查询的 {@code Object[]{id, count}} 转成 Map。
     *
     * <p>结果里不补 0 —— 调用方用 {@code getOrDefault(id, 0L)} 即可，
     * 补零只会让返回的 JSON 多出一堆零值。</p>
     */
    public Map<Long, Long> toCountMap(List<Object[]> rows) {
        Map<Long, Long> counts = new LinkedHashMap<>();
        for (Object[] row : rows) {
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    /** 供服务层复用：按类型取一次"id → 名称"，用于"我的评论"里显示评论对象 */
    public Map<Long, String> titlesOf(BusinessType type, Collection<Long> ids) {
        return resolve(type, ids).values().stream()
                .filter(TargetInfo::available)
                .collect(Collectors.toMap(TargetInfo::id, TargetInfo::title, (a, b) -> a));
    }
}
