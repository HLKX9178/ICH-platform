package com.example.heritage.content.service;

import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.content.dto.ArticleSaveDTO;
import com.example.heritage.content.dto.ArticleStatusDTO;
import com.example.heritage.content.entity.Article;
import com.example.heritage.content.repository.ArticleRepository;
import com.example.heritage.content.vo.ArticleDetailVO;
import com.example.heritage.content.vo.ArticleListVO;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 资讯：前台浏览、后台增删改与发布。
 *
 * <p>与项目、活动的最大差别是**不审核**：资讯由运营自己撰写发布，
 * 没有外部提交者，套一层审核只会多出一堆自己审自己的待办。
 * 因此它只有"草稿 / 已发布 / 已下架"三态。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final HeritageProjectRepository projectRepository;

    // ---------------------------------------------------------------
    // 前台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ArticleListVO> publicPage(String keyword, Long projectId, int page, int size) {
        Specification<Article> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("publishStatus"), PublishStatus.PUBLISHED));
            if (projectId != null) {
                predicates.add(cb.equal(root.get("projectId"), projectId));
            }
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("summary")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        // 置顶 → 手工序 → 最新：置顶文章不参与分页排序是运营的常见预期
        Sort sort = Sort.by(Sort.Order.desc("top"), Sort.Order.asc("sortOrder"), Sort.Order.desc("id"));
        return pageOf(spec, page, size, sort);
    }

    @Transactional
    public ArticleDetailVO publicDetail(Long id) {
        Article article = articleRepository.findById(id)
                .filter(item -> item.getPublishStatus() == PublishStatus.PUBLISHED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "资讯不存在或已下架"));

        articleRepository.increaseViewCount(id);
        // 自增后实体里的 viewCount 是旧值（UPDATE 走的是另一条语句），
        // 这里手工 +1 让响应与页面显示一致，不为了一个数字再查一次库
        article.setViewCount(article.getViewCount() + 1);
        return ArticleDetailVO.of(article, projectNameOf(article.getProjectId()));
    }

    // ---------------------------------------------------------------
    // 后台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ArticleListVO> adminPage(PublishStatus status, String keyword, int page, int size) {
        Specification<Article> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("publishStatus"), status));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size, Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional(readOnly = true)
    public ArticleDetailVO adminDetail(Long id) {
        Article article = requireArticle(id);
        return ArticleDetailVO.of(article, projectNameOf(article.getProjectId()));
    }

    @Transactional
    public ArticleDetailVO create(ArticleSaveDTO dto) {
        requireProjectExists(dto.projectId());

        Article article = new Article();
        apply(article, dto);
        article.setPublishStatus(PublishStatus.DRAFT);
        article.setCreatedBy(SecurityUtils.currentAccountId());
        articleRepository.save(article);

        log.info("新增资讯 id={} title={} 创建人={}", article.getId(), article.getTitle(), article.getCreatedBy());
        return ArticleDetailVO.of(article, projectNameOf(article.getProjectId()));
    }

    @Transactional
    public ArticleDetailVO update(Long id, ArticleSaveDTO dto) {
        Article article = requireArticle(id);
        requireProjectExists(dto.projectId());
        apply(article, dto);
        return ArticleDetailVO.of(article, projectNameOf(article.getProjectId()));
    }

    /**
     * 发布 / 下架。
     *
     * <p>发布前必须有正文：资讯的价值全在正文，只有标题的文章发出去是一张空页。
     * 摘要与封面不作为硬条件——政策类短讯常常没有配图。</p>
     */
    @Transactional
    public void changeStatus(Long id, ArticleStatusDTO dto) {
        Article article = requireArticle(id);
        if (dto.publishStatus() == PublishStatus.PUBLISHED && !StringUtils.hasText(article.getContent())) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "发布前请先填写正文");
        }
        if (article.getPublishStatus() == dto.publishStatus()) {
            return;
        }
        article.setPublishStatus(dto.publishStatus());
        log.info("资讯 {} 发布状态变更为 {}", id, dto.publishStatus());
    }

    @Transactional
    public void delete(Long id) {
        Article article = requireArticle(id);
        articleRepository.delete(article);
        log.info("删除资讯 id={} title={}", id, article.getTitle());
    }

    // ---------------------------------------------------------------

    /**
     * 置顶与排序的兜底：null 视为 false / 0。
     *
     * <p>不用 {@code @NotNull} 强制前端每次传：编辑表单里这几项是次要字段，
     * 漏传就让保存失败，体验上很突兀。</p>
     */
    private void apply(Article article, ArticleSaveDTO dto) {
        article.setTitle(dto.title().trim());
        article.setCover(dto.cover());
        article.setSummary(dto.summary());
        article.setContent(dto.content());
        article.setVideoUrl(dto.videoUrl());
        article.setAuthor(dto.author());
        article.setSource(dto.source());
        article.setProjectId(dto.projectId());
        article.setTop(Boolean.TRUE.equals(dto.top()));
        article.setSortOrder(dto.sortOrder() == null ? 0 : dto.sortOrder());
    }

    private Article requireArticle(Long id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "资讯不存在"));
    }

    private void requireProjectExists(Long projectId) {
        if (projectId != null && !projectRepository.existsById(projectId)) {
            throw BizException.of(ErrorCode.NOT_FOUND, "关联项目不存在");
        }
    }

    private PageResult<ArticleListVO> pageOf(Specification<Article> spec, int page, int size, Sort sort) {
        Page<Article> result = articleRepository.findAll(spec, PageRequests.of(page, size, sort));
        List<Article> articles = result.getContent();

        Map<Long, String> projectNames = projectNames(articles.stream()
                .map(Article::getProjectId).filter(Objects::nonNull).distinct().toList());

        List<ArticleListVO> records = articles.stream()
                .map(article -> ArticleListVO.of(article,
                        article.getProjectId() == null ? null : projectNames.get(article.getProjectId())))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    private Map<Long, String> projectNames(Collection<Long> projectIds) {
        Map<Long, String> names = new HashMap<>();
        if (projectIds.isEmpty()) {
            return names;
        }
        for (HeritageProject project : projectRepository.findAllById(projectIds)) {
            names.put(project.getId(), project.getName());
        }
        return names;
    }

    private String projectNameOf(Long projectId) {
        if (projectId == null) {
            return null;
        }
        return projectRepository.findById(projectId).map(HeritageProject::getName).orElse(null);
    }
}
