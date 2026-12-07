package com.example.heritage.account.service;

import com.example.heritage.account.entity.InheritorField;
import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorFieldRepository;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.account.vo.PublicInheritorDetailVO;
import com.example.heritage.account.vo.PublicInheritorVO;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.heritage.entity.HeritageCategory;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.entity.ProjectInheritor;
import com.example.heritage.heritage.enums.PublishStatus;
import com.example.heritage.heritage.repository.HeritageCategoryRepository;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.heritage.repository.ProjectInheritorRepository;
import com.example.heritage.heritage.vo.ProjectListVO;
import com.example.heritage.lineage.service.LineageService;
import com.example.heritage.work.entity.Work;
import com.example.heritage.work.repository.WorkRepository;
import com.example.heritage.work.vo.WorkListVO;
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
import java.util.Objects;

/**
 * 前台传承人：列表与详情。
 *
 * <p>两处过滤是硬要求，写在这里而不是交给前端判断：</p>
 * <ul>
 *   <li>只展示 {@code auditStatus = PASSED} 的档案；</li>
 *   <li>详情里的项目只留 {@code PUBLISHED}，作品只留 {@code PASSED}。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PublicInheritorService {

    /** 详情页的代表作最多展示 6 件，再多就该引导去"全部作品"列表 */
    private static final int DETAIL_WORK_LIMIT = 6;

    private final InheritorProfileRepository inheritorProfileRepository;
    private final InheritorFieldRepository inheritorFieldRepository;
    private final ProjectInheritorRepository projectInheritorRepository;
    private final HeritageProjectRepository projectRepository;
    private final HeritageCategoryRepository categoryRepository;
    private final WorkRepository workRepository;
    private final LineageService lineageService;

    @Transactional(readOnly = true)
    public PageResult<PublicInheritorVO> page(String keyword, String fieldCode, int page, int size) {
        // 领域筛选先反查 ID 集合，再进分页条件：让数据库做一次 in 判断，
        // 比在内存里过滤整页数据再丢一半靠谱（会破坏分页总数）
        List<Long> fieldFilteredIds = null;
        if (StringUtils.hasText(fieldCode)) {
            fieldFilteredIds = inheritorFieldRepository.findByFieldCode(fieldCode.trim()).stream()
                    .map(InheritorField::getInheritorId)
                    .distinct()
                    .toList();
            if (fieldFilteredIds.isEmpty()) {
                return PageResult.empty(page, size);
            }
        }
        List<Long> ids = fieldFilteredIds;

        Specification<InheritorProfile> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("auditStatus"), AuditStatus.PASSED));
            if (ids != null) {
                predicates.add(root.get("id").in(ids));
            }
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("realName")), like),
                        cb.like(cb.lower(root.get("styleSchool")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<InheritorProfile> result = inheritorProfileRepository.findAll(spec,
                PageRequests.of(page, size, Sort.by(Sort.Direction.ASC, "id")));

        Map<Long, List<String>> fieldCodes = loadFieldCodes(result.getContent().stream()
                .map(InheritorProfile::getId).toList());
        List<PublicInheritorVO> records = result.getContent().stream()
                .map(profile -> PublicInheritorVO.of(profile,
                        fieldCodes.getOrDefault(profile.getId(), List.of())))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    /**
     * 前台传承人详情。
     *
     * <p>未通过审核的档案返回 404 而不是 403：与项目、作品的处理保持一致，
     * 对外不确认"这条数据存在但你不能看"。</p>
     */
    @Transactional(readOnly = true)
    public PublicInheritorDetailVO detail(Long id) {
        InheritorProfile profile = inheritorProfileRepository.findById(id)
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "传承人不存在或尚未通过审核"));

        Map<Long, List<String>> fieldCodes = loadFieldCodes(List.of(id));

        return PublicInheritorDetailVO.of(profile,
                fieldCodes.getOrDefault(id, List.of()),
                loadProjects(id),
                loadWorks(profile),
                workRepository.countByInheritorIdAndAuditStatus(id, AuditStatus.PASSED),
                lineageService.publicGraph(id, 1));
    }

    // ---------------------------------------------------------------
    // 内部
    // ---------------------------------------------------------------

    private List<ProjectListVO> loadProjects(Long inheritorId) {
        List<Long> projectIds = projectInheritorRepository.findByInheritorId(inheritorId).stream()
                .map(ProjectInheritor::getProjectId)
                .distinct()
                .toList();
        if (projectIds.isEmpty()) {
            return List.of();
        }
        List<HeritageProject> projects = projectRepository.findAllById(projectIds).stream()
                .filter(project -> project.getPublishStatus() == PublishStatus.PUBLISHED)
                .toList();
        if (projects.isEmpty()) {
            return List.of();
        }
        Map<Long, String> categoryNames = loadCategoryNames(projects.stream()
                .map(HeritageProject::getCategoryId).distinct().toList());
        return projects.stream()
                .map(project -> ProjectListVO.of(project,
                        categoryNames.getOrDefault(project.getCategoryId(), "未分类")))
                .toList();
    }

    private List<WorkListVO> loadWorks(InheritorProfile profile) {
        List<Work> works = workRepository
                .findByInheritorIdAndAuditStatusOrderByIdDesc(profile.getId(), AuditStatus.PASSED)
                .stream().limit(DETAIL_WORK_LIMIT).toList();
        if (works.isEmpty()) {
            return List.of();
        }
        List<Long> projectIds = works.stream().map(Work::getProjectId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> projectNames = new HashMap<>();
        if (!projectIds.isEmpty()) {
            for (HeritageProject project : projectRepository.findAllById(projectIds)) {
                projectNames.put(project.getId(), project.getName());
            }
        }
        return works.stream()
                .map(work -> WorkListVO.of(work, projectNames.get(work.getProjectId()), profile.getRealName()))
                .toList();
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

    private Map<Long, List<String>> loadFieldCodes(List<Long> inheritorIds) {
        if (inheritorIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<String>> grouped = new HashMap<>();
        for (InheritorField field : inheritorFieldRepository.findByInheritorIdIn(inheritorIds)) {
            grouped.computeIfAbsent(field.getInheritorId(), key -> new ArrayList<>())
                    .add(field.getFieldCode());
        }
        return grouped;
    }
}
