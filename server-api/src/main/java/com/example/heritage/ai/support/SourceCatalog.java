package com.example.heritage.ai.support;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.enums.BusinessType;
import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.content.entity.Activity;
import com.example.heritage.content.entity.Article;
import com.example.heritage.content.repository.ActivityRepository;
import com.example.heritage.content.repository.ArticleRepository;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.product.entity.Product;
import com.example.heritage.product.repository.ProductRepository;
import com.example.heritage.work.entity.Work;
import com.example.heritage.work.repository.WorkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 知识来源目录：把六类业务对象翻译成"可入库的文本 + 元数据 + 是否公开"。
 *
 * <p>为什么要单独一层：入库和检索都要回答"这条内容现在能不能给 AI 用"。
 * 规则分散到六个服务里，迟早会出现"下架了但还能被检索到"的情况。</p>
 *
 * <p>与互动模块的 TargetResolver 有相似之处，但两者取的东西不同：
 * 那边要标题封面做卡片，这边要正文做语料，因此不强行合并。</p>
 */
@Component
@RequiredArgsConstructor
public class SourceCatalog {

    /**
     * 业务时间在库里是 {@code timestamptz}，映射成 {@code Instant}。
     * {@code Instant} 没有年/月/日字段，必须先固定时区再格式化，
     * 否则抛 UnsupportedTemporalTypeException（YearOfEra）。
     */
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.of("Asia/Shanghai"));

    private final HeritageProjectRepository projectRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final WorkRepository workRepository;
    private final ArticleRepository articleRepository;
    private final ActivityRepository activityRepository;
    private final ProductRepository productRepository;

    /**
     * 一条可入库来源。
     *
     * @param title    来源标题，切块时作前缀，检索命中后作引用显示
     * @param body     正文（富文本，入库前由 Chunker 转纯文本）
     * @param metadata 附加信息，写进 ai_chunk.metadata，便于排查"这段话出自哪"
     * @param visible  是否对前台可见；不可见的来源不会被索引，已有切片应删除
     */
    public record SourceDoc(Long id, BusinessType type, String title, String body,
                            Map<String, Object> metadata, boolean visible, java.time.Instant updatedAt) {
    }

    public Optional<SourceDoc> load(BusinessType type, Long id) {
        return switch (type) {
            case PROJECT -> projectRepository.findById(id).map(this::fromProject);
            case INHERITOR -> inheritorProfileRepository.findById(id).map(this::fromInheritor);
            case WORK -> workRepository.findById(id).map(this::fromWork);
            case ARTICLE -> articleRepository.findById(id).map(this::fromArticle);
            case ACTIVITY -> activityRepository.findById(id).map(this::fromActivity);
            case PRODUCT -> productRepository.findById(id).map(this::fromProduct);
        };
    }

    /** 重建时按类型取全部 ID；数量在课程规模下可控，不做流式分页 */
    public List<Long> allIds(BusinessType type) {
        return switch (type) {
            case PROJECT -> projectRepository.findAll().stream().map(HeritageProject::getId).toList();
            case INHERITOR -> inheritorProfileRepository.findAll().stream().map(InheritorProfile::getId).toList();
            case WORK -> workRepository.findAll().stream().map(Work::getId).toList();
            case ARTICLE -> articleRepository.findAll().stream().map(Article::getId).toList();
            case ACTIVITY -> activityRepository.findAll().stream().map(Activity::getId).toList();
            case PRODUCT -> productRepository.findAll().stream().map(Product::getId).toList();
        };
    }

    /**
     * 批量取"当前仍公开"的 ID。
     *
     * <p>检索后的二次过滤：切片是入库时的快照，内容可能已经下架而切片还在。
     * 每类一次查询，不按条查。</p>
     */
    public Set<Long> visibleIds(BusinessType type, Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        Set<Long> visible = new HashSet<>();
        switch (type) {
            case PROJECT -> projectRepository.findAllById(ids).stream()
                    .filter(item -> item.getPublishStatus() == PublishStatus.PUBLISHED)
                    .forEach(item -> visible.add(item.getId()));
            case INHERITOR -> inheritorProfileRepository.findAllById(ids).stream()
                    .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                    .forEach(item -> visible.add(item.getId()));
            case WORK -> workRepository.findAllById(ids).stream()
                    .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                    .forEach(item -> visible.add(item.getId()));
            case ARTICLE -> articleRepository.findAllById(ids).stream()
                    .filter(item -> item.getPublishStatus() == PublishStatus.PUBLISHED)
                    .forEach(item -> visible.add(item.getId()));
            case ACTIVITY -> activityRepository.findAllById(ids).stream()
                    .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                    .forEach(item -> visible.add(item.getId()));
            case PRODUCT -> productRepository.findAllById(ids).stream()
                    .filter(item -> item.getAuditStatus() == AuditStatus.PASSED
                            && Boolean.TRUE.equals(item.getOnShelf()))
                    .forEach(item -> visible.add(item.getId()));
        }
        return visible;
    }

    // ---------------------------------------------------------------

    private SourceDoc fromProject(HeritageProject project) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("level", project.getLevel() == null ? null : project.getLevel().getLabel());
        metadata.put("regionCode", project.getRegionCode());
        metadata.put("era", project.getOriginEra());

        String body = join(project.getSummary(), project.getContent());
        return new SourceDoc(project.getId(), BusinessType.PROJECT, project.getName(), body, metadata,
                project.getPublishStatus() == PublishStatus.PUBLISHED, project.getUpdatedAt());
    }

    private SourceDoc fromInheritor(InheritorProfile profile) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("regionCode", profile.getRegionCode());
        metadata.put("styleSchool", profile.getStyleSchool());
        metadata.put("practiceYears", profile.getPracticeYears());

        // 档案没有"正文"，把能说明其人的字段拼起来，避免入库空文本
        String body = join(profile.getStyleSchool(), profile.getHonors(), profile.getBio());
        return new SourceDoc(profile.getId(), BusinessType.INHERITOR, profile.getRealName(), body, metadata,
                profile.getAuditStatus() == AuditStatus.PASSED, profile.getUpdatedAt());
    }

    private SourceDoc fromWork(Work work) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("inheritorId", work.getInheritorId());
        metadata.put("representative", work.getRepresentative());

        String body = join(work.getSummary(), work.getDescription());
        return new SourceDoc(work.getId(), BusinessType.WORK, work.getTitle(), body, metadata,
                work.getAuditStatus() == AuditStatus.PASSED, work.getUpdatedAt());
    }

    private SourceDoc fromArticle(Article article) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("author", article.getAuthor());
        metadata.put("source", article.getSource());

        String body = join(article.getSummary(), article.getContent());
        return new SourceDoc(article.getId(), BusinessType.ARTICLE, article.getTitle(), body, metadata,
                article.getPublishStatus() == PublishStatus.PUBLISHED, article.getUpdatedAt());
    }

    private SourceDoc fromActivity(Activity activity) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("location", activity.getLocationName());
        metadata.put("startTime", activity.getStartTime() == null ? null : DATE.format(activity.getStartTime()));

        String body = join(activity.getSummary(), activity.getContent(), activity.getAddress());
        return new SourceDoc(activity.getId(), BusinessType.ACTIVITY, activity.getTitle(), body, metadata,
                activity.getAuditStatus() == AuditStatus.PASSED, activity.getUpdatedAt());
    }

    private SourceDoc fromProduct(Product product) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("price", product.getPrice());
        metadata.put("category", product.getCategory() == null ? null : product.getCategory().name());

        String body = join(product.getSummary(), product.getDescription(), product.getCraft(), product.getMeaning());
        boolean visible = product.getAuditStatus() == AuditStatus.PASSED
                && Boolean.TRUE.equals(product.getOnShelf());
        return new SourceDoc(product.getId(), BusinessType.PRODUCT, product.getName(), body, metadata, visible,
                product.getUpdatedAt());
    }

    /** 用换行拼段落：换行是切块的天然断点，比用逗号连起来更不容易把两件事混在一块 */
    private String join(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                if (!builder.isEmpty()) {
                    builder.append('\n');
                }
                builder.append(part);
            }
        }
        return builder.toString();
    }
}
