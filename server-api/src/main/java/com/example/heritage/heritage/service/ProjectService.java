package com.example.heritage.heritage.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.heritage.dto.MediaItemDTO;
import com.example.heritage.heritage.dto.MediaSaveDTO;
import com.example.heritage.heritage.dto.ProjectInheritorsDTO;
import com.example.heritage.heritage.dto.ProjectSaveDTO;
import com.example.heritage.heritage.dto.ProjectStatusDTO;
import com.example.heritage.heritage.entity.HeritageCategory;
import com.example.heritage.heritage.entity.HeritageMedia;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.entity.ProjectInheritor;
import com.example.heritage.heritage.enums.ProjectLevel;
import com.example.heritage.heritage.enums.PublishStatus;
import com.example.heritage.heritage.repository.HeritageCategoryRepository;
import com.example.heritage.heritage.repository.HeritageMediaRepository;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.heritage.repository.ProjectInheritorRepository;
import com.example.heritage.heritage.vo.InheritorBriefVO;
import com.example.heritage.heritage.vo.MediaVO;
import com.example.heritage.heritage.vo.ProjectDetailVO;
import com.example.heritage.heritage.vo.ProjectListVO;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 非遗项目：前台浏览与后台维护。
 *
 * <p>前台与后台的差别只有一条：前台永远只看 {@code PUBLISHED}，
 * 后台可以按状态任意筛。因此两套分页共用一个 Specification 构造器，
 * 只在入口处决定是否强制加状态条件。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final HeritageProjectRepository projectRepository;
    private final HeritageCategoryRepository categoryRepository;
    private final HeritageMediaRepository mediaRepository;
    private final ProjectInheritorRepository projectInheritorRepository;
    private final InheritorProfileRepository inheritorProfileRepository;

    // ---------------------------------------------------------------
    // 前台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ProjectListVO> publicPage(Long categoryId, ProjectLevel level, String keyword,
                                                int page, int size) {
        Specification<HeritageProject> spec = buildSpec(categoryId, level, PublishStatus.PUBLISHED, keyword);
        return pageOf(spec, page, size);
    }

    /**
     * 前台详情：只放行已发布的项目，并累加浏览量。
     *
     * <p>草稿与下架项目一律返回 404 而不是 403——对访客来说"不存在"与"无权看"
     * 没有必要区分，返回 403 反而确认了这条数据存在。</p>
     */
    @Transactional
    public ProjectDetailVO publicDetail(Long id) {
        HeritageProject existing = projectRepository.findById(id)
                .filter(project -> project.getPublishStatus() == PublishStatus.PUBLISHED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "项目不存在或未发布"));

        projectRepository.increaseViewCount(id);
        HeritageProject refreshed = projectRepository.findById(id).orElseThrow();
        return assemble(refreshed, true);
    }

    // ---------------------------------------------------------------
    // 后台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ProjectListVO> adminPage(Long categoryId, ProjectLevel level, PublishStatus status,
                                               String keyword, int page, int size) {
        Specification<HeritageProject> spec = buildSpec(categoryId, level, status, keyword);
        return pageOf(spec, page, size);
    }

    @Transactional(readOnly = true)
    public ProjectDetailVO adminDetail(Long id) {
        HeritageProject project = projectRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "项目不存在"));
        return assemble(project, false);
    }

    @Transactional
    public ProjectDetailVO create(ProjectSaveDTO dto) {
        requireCategory(dto.categoryId());

        HeritageProject project = new HeritageProject();
        apply(project, dto);
        project.setPublishStatus(PublishStatus.DRAFT);
        project.setCreatedBy(SecurityUtils.currentAccountId());
        projectRepository.save(project);

        log.info("新增项目 id={} name={} 创建人={}", project.getId(), project.getName(), project.getCreatedBy());
        return assemble(project, false);
    }

    @Transactional
    public ProjectDetailVO update(Long id, ProjectSaveDTO dto) {
        HeritageProject project = projectRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "项目不存在"));
        requireCategory(dto.categoryId());

        apply(project, dto);
        return assemble(project, false);
    }

    /**
     * 上下架。
     *
     * <p>发布前必须已有封面与摘要：列表页要展示它们，缺了会是一片空白卡片。
     * 这是运营规则，不是技术约束，所以放在 Service 而不是数据库 check。</p>
     */
    @Transactional
    public void changeStatus(Long id, ProjectStatusDTO dto) {
        HeritageProject project = projectRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "项目不存在"));

        if (dto.publishStatus() == PublishStatus.PUBLISHED
                && (!StringUtils.hasText(project.getCover()) || !StringUtils.hasText(project.getSummary()))) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "发布前请先填写封面与摘要");
        }
        if (project.getPublishStatus() == dto.publishStatus()) {
            return;
        }
        project.setPublishStatus(dto.publishStatus());
        log.info("项目 {} 发布状态变更为 {}", id, dto.publishStatus());
    }

    @Transactional
    public void delete(Long id) {
        HeritageProject project = projectRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "项目不存在"));
        // 媒体与关联由数据库外键 ON DELETE CASCADE 清理，应用层不重复删
        projectRepository.delete(project);
        log.info("删除项目 id={} name={}", id, project.getName());
    }

    /**
     * 整组保存媒体：先清空再按提交顺序写入。
     *
     * <p>不做逐条 diff：媒体顺序本身就是内容的一部分，逐条比对反而更难保证顺序正确。</p>
     */
    @Transactional
    public List<MediaVO> saveMedia(Long id, MediaSaveDTO dto) {
        requireProject(id);
        mediaRepository.deleteByProjectId(id);

        List<MediaItemDTO> items = dto.items() == null ? List.of() : dto.items();
        List<HeritageMedia> entities = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            MediaItemDTO item = items.get(index);
            HeritageMedia media = new HeritageMedia();
            media.setProjectId(id);
            media.setMediaType(item.mediaType());
            media.setUrl(item.url().trim());
            media.setTitle(item.title());
            media.setSortOrder(item.sortOrder() != null ? item.sortOrder() : index);
            entities.add(media);
        }
        mediaRepository.saveAll(entities);
        return entities.stream().map(MediaVO::from).toList();
    }

    /**
     * 整组保存关联传承人。
     *
     * <p>会校验每个 ID 都存在于档案表：传错一个不存在的 ID 就静默跳过，
     * 会让运营以为"已经关联上了"，实际详情页是空的。</p>
     */
    @Transactional
    public List<InheritorBriefVO> saveInheritors(Long id, ProjectInheritorsDTO dto) {
        requireProject(id);
        List<Long> inheritorIds = dto.inheritorIds() == null ? List.of()
                : dto.inheritorIds().stream().filter(java.util.Objects::nonNull).distinct().toList();

        Map<Long, InheritorProfile> profiles = inheritorProfileRepository.findAllById(inheritorIds).stream()
                .collect(Collectors.toMap(InheritorProfile::getId, Function.identity()));
        if (profiles.size() != inheritorIds.size()) {
            throw BizException.of(ErrorCode.NOT_FOUND, "存在无效的传承人档案 ID");
        }

        projectInheritorRepository.deleteByProjectId(id);
        List<ProjectInheritor> links = new ArrayList<>();
        for (int index = 0; index < inheritorIds.size(); index++) {
            ProjectInheritor link = new ProjectInheritor();
            link.setProjectId(id);
            link.setInheritorId(inheritorIds.get(index));
            link.setSortOrder(index);
            links.add(link);
        }
        projectInheritorRepository.saveAll(links);

        return inheritorIds.stream().map(profiles::get).map(InheritorBriefVO::from).toList();
    }

    // ---------------------------------------------------------------
    // 内部
    // ---------------------------------------------------------------

    private PageResult<ProjectListVO> pageOf(Specification<HeritageProject> spec, int page, int size) {
        Page<HeritageProject> result = projectRepository.findAll(spec,
                PageRequests.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        Map<Long, String> categoryNames = loadCategoryNames(result.getContent().stream()
                .map(HeritageProject::getCategoryId).distinct().toList());

        List<ProjectListVO> records = result.getContent().stream()
                .map(project -> ProjectListVO.of(project,
                        categoryNames.getOrDefault(project.getCategoryId(), "未分类")))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    private Specification<HeritageProject> buildSpec(Long categoryId, ProjectLevel level,
                                                     PublishStatus status, String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (level != null) {
                predicates.add(cb.equal(root.get("level"), level));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("publishStatus"), status));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Map<Long, String> loadCategoryNames(List<Long> categoryIds) {
        if (categoryIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (HeritageCategory category : categoryRepository.findAllById(categoryIds)) {
            names.put(category.getId(), category.getName());
        }
        return names;
    }

    private ProjectDetailVO assemble(HeritageProject project, boolean onlyPassedInheritors) {
        String categoryName = categoryRepository.findById(project.getCategoryId())
                .map(HeritageCategory::getName).orElse("未分类");

        List<MediaVO> media = mediaRepository.findByProjectIdOrderBySortOrderAscIdAsc(project.getId())
                .stream().map(MediaVO::from).toList();

        List<Long> inheritorIds = projectInheritorRepository
                .findByProjectIdOrderBySortOrderAscIdAsc(project.getId())
                .stream().map(ProjectInheritor::getInheritorId).toList();

        List<InheritorBriefVO> inheritors = inheritorIds.isEmpty() ? List.of()
                : inheritorProfileRepository.findAllById(inheritorIds).stream()
                .filter(profile -> !onlyPassedInheritors || profile.getAuditStatus() == AuditStatus.PASSED)
                .map(InheritorBriefVO::from)
                .toList();

        return ProjectDetailVO.of(project, categoryName, media, inheritors);
    }

    private void requireProject(Long id) {
        if (!projectRepository.existsById(id)) {
            throw BizException.of(ErrorCode.NOT_FOUND, "项目不存在");
        }
    }

    private void requireCategory(Long categoryId) {
        if (!categoryRepository.existsById(categoryId)) {
            throw BizException.of(ErrorCode.NOT_FOUND, "所属门类不存在");
        }
    }

    private void apply(HeritageProject project, ProjectSaveDTO dto) {
        project.setCategoryId(dto.categoryId());
        project.setName(dto.name().trim());
        project.setLevel(dto.level());
        project.setRegionCode(dto.regionCode());
        project.setCover(dto.cover());
        project.setSummary(dto.summary());
        project.setContent(dto.content());
        project.setOriginLng(dto.originLng());
        project.setOriginLat(dto.originLat());
        project.setOriginEra(dto.originEra());
    }
}
