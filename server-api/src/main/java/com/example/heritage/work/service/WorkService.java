package com.example.heritage.work.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.heritage.vo.InheritorBriefVO;
import com.example.heritage.security.SecurityUtils;
import com.example.heritage.work.dto.WorkAuditDTO;
import com.example.heritage.work.dto.WorkHotspotSaveDTO;
import com.example.heritage.work.dto.WorkImageSaveDTO;
import com.example.heritage.work.dto.WorkSaveDTO;
import com.example.heritage.work.entity.Work;
import com.example.heritage.work.entity.WorkHotspot;
import com.example.heritage.work.entity.WorkImage;
import com.example.heritage.work.repository.WorkHotspotRepository;
import com.example.heritage.work.repository.WorkImageRepository;
import com.example.heritage.work.repository.WorkRepository;
import com.example.heritage.work.vo.WorkDetailVO;
import com.example.heritage.work.vo.WorkHotspotVO;
import com.example.heritage.work.vo.WorkImageVO;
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

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 作品：前台浏览、传承人维护、后台审核。
 *
 * <p>归属校验不靠"传 ID 再比对"，而是两步都做：</p>
 * <ol>
 *   <li>先按当前登录账号查出自己的档案，查不到直接 404；</li>
 *   <li>再比对作品的 {@code inheritorId}，不一致返回 403。</li>
 * </ol>
 * <p>只要有一处漏写，越权就成立了，所以两步都保留。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkService {

    private final WorkRepository workRepository;
    private final WorkImageRepository workImageRepository;
    private final WorkHotspotRepository workHotspotRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final HeritageProjectRepository projectRepository;

    // ---------------------------------------------------------------
    // 前台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<WorkListVO> publicPage(Long projectId, Long inheritorId, int page, int size) {
        Specification<Work> spec = buildSpec(projectId, inheritorId, AuditStatus.PASSED, null);
        // 代表作排前：列表首屏就该是最能代表这位手艺人的那件
        Sort sort = Sort.by(Sort.Order.desc("representative"), Sort.Order.desc("id"));
        return pageOf(spec, page, size, sort);
    }

    /**
     * 前台详情：只放行已通过审核的作品，并累加浏览量。
     *
     * <p>浏览量自增后重新查一次库：批量 UPDATE 绕过了持久化上下文，
     * 不重新读会返回自增前的旧值（前端看到"点了没变化"）。</p>
     */
    @Transactional
    public WorkDetailVO publicDetail(Long id) {
        workRepository.findById(id)
                .filter(work -> work.getAuditStatus() == AuditStatus.PASSED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "作品不存在或未通过审核"));

        workRepository.increaseViewCount(id);
        Work refreshed = workRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "作品不存在"));
        return assemble(refreshed);
    }

    // ---------------------------------------------------------------
    // 传承人工作台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<WorkListVO> mine(AuditStatus auditStatus, Long projectId, int page, int size) {
        InheritorProfile profile = myProfile();
        Specification<Work> spec = buildSpec(projectId, profile.getId(), auditStatus, null);
        return pageOf(spec, page, size, Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional(readOnly = true)
    public WorkDetailVO myDetail(Long id) {
        return assemble(requireOwnWork(id, myProfile()));
    }

    @Transactional
    public WorkDetailVO create(WorkSaveDTO dto) {
        InheritorProfile profile = myProfile();
        if (profile.getAuditStatus() != AuditStatus.PASSED) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "档案通过审核后才能发布作品");
        }
        requireProjectExists(dto.projectId());

        Work work = new Work();
        work.setInheritorId(profile.getId());
        apply(work, dto);
        work.setAuditStatus(AuditStatus.PENDING);
        workRepository.save(work);

        log.info("新增作品 id={} title={} 作者={}", work.getId(), work.getTitle(), profile.getRealName());
        return assemble(work);
    }

    /**
     * 修改作品。
     *
     * <p>改完一律退回待审核：作品是前台可见内容，允许"审完再改"等于审核作废。
     * 同时清空上一轮审核痕迹，避免界面出现"已通过 + 驳回意见"的自相矛盾状态。</p>
     */
    @Transactional
    public WorkDetailVO update(Long id, WorkSaveDTO dto) {
        InheritorProfile profile = myProfile();
        Work work = requireOwnWork(id, profile);
        requireProjectExists(dto.projectId());

        apply(work, dto);
        if (work.getAuditStatus() != AuditStatus.PENDING) {
            work.setAuditStatus(AuditStatus.PENDING);
            work.setReviewerId(null);
            work.setReviewedAt(null);
            work.setReviewComment(null);
            log.info("作品 {} 被作者修改，退回待审核", id);
        }
        return assemble(work);
    }

    @Transactional
    public void delete(Long id) {
        Work work = requireOwnWork(id, myProfile());
        // 图集与热点由外键 ON DELETE CASCADE 清理
        workRepository.delete(work);
        log.info("删除作品 id={} title={}", id, work.getTitle());
    }

    /** 图集整组保存：先清空再按提交顺序写入，顺序即内容。 */
    @Transactional
    public List<WorkImageVO> saveImages(Long id, WorkImageSaveDTO dto) {
        requireOwnWork(id, myProfile());
        workImageRepository.deleteByWorkId(id);

        List<WorkImageSaveDTO.Item> items = dto.items() == null ? List.of() : dto.items();
        List<WorkImage> entities = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            WorkImageSaveDTO.Item item = items.get(index);
            WorkImage image = new WorkImage();
            image.setWorkId(id);
            image.setUrl(item.url().trim());
            image.setCaption(item.caption());
            image.setSortOrder(item.sortOrder() != null ? item.sortOrder() : index);
            entities.add(image);
        }
        workImageRepository.saveAll(entities);
        return entities.stream().map(WorkImageVO::from).toList();
    }

    /** 热点整组保存；坐标范围由 DTO 上的 @DecimalMin/@DecimalMax 拦住。 */
    @Transactional
    public List<WorkHotspotVO> saveHotspots(Long id, WorkHotspotSaveDTO dto) {
        requireOwnWork(id, myProfile());
        workHotspotRepository.deleteByWorkId(id);

        List<WorkHotspotSaveDTO.Item> items = dto.items() == null ? List.of() : dto.items();
        List<WorkHotspot> entities = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            WorkHotspotSaveDTO.Item item = items.get(index);
            WorkHotspot hotspot = new WorkHotspot();
            hotspot.setWorkId(id);
            hotspot.setXPercent(item.xPercent());
            hotspot.setYPercent(item.yPercent());
            hotspot.setTitle(item.title().trim());
            hotspot.setDescription(item.description());
            hotspot.setSortOrder(item.sortOrder() != null ? item.sortOrder() : index);
            entities.add(hotspot);
        }
        workHotspotRepository.saveAll(entities);
        return entities.stream().map(WorkHotspotVO::from).toList();
    }

    // ---------------------------------------------------------------
    // 后台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<WorkListVO> adminPage(AuditStatus auditStatus, String keyword, int page, int size) {
        Specification<Work> spec = buildSpec(null, null, auditStatus, keyword);
        return pageOf(spec, page, size, Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional(readOnly = true)
    public WorkDetailVO adminDetail(Long id) {
        return assemble(requireWork(id));
    }

    @Transactional
    public WorkDetailVO audit(Long id, WorkAuditDTO dto) {
        if (dto.auditStatus() == AuditStatus.PENDING) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "审核结论只能是 PASSED 或 REJECTED");
        }
        if (dto.auditStatus() == AuditStatus.REJECTED && !StringUtils.hasText(dto.reviewComment())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "驳回时必须填写审核意见");
        }

        Work work = requireWork(id);
        work.setAuditStatus(dto.auditStatus());
        work.setReviewerId(SecurityUtils.currentAccountId());
        work.setReviewedAt(Instant.now());
        work.setReviewComment(dto.reviewComment());
        log.info("作品审核 id={} 结论={} 审核人={}", id, dto.auditStatus(), work.getReviewerId());
        return assemble(work);
    }

    // ---------------------------------------------------------------
    // 内部
    // ---------------------------------------------------------------

    private InheritorProfile myProfile() {
        return inheritorProfileRepository.findByAccountId(SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "尚未提交传承人入驻申请"));
    }

    private Work requireOwnWork(Long id, InheritorProfile profile) {
        Work work = requireWork(id);
        if (!Objects.equals(work.getInheritorId(), profile.getId())) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能操作自己的作品");
        }
        return work;
    }

    private Work requireWork(Long id) {
        return workRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "作品不存在"));
    }

    private void requireProjectExists(Long projectId) {
        if (projectId != null && !projectRepository.existsById(projectId)) {
            throw BizException.of(ErrorCode.NOT_FOUND, "所属项目不存在");
        }
    }

    private void apply(Work work, WorkSaveDTO dto) {
        work.setProjectId(dto.projectId());
        work.setTitle(dto.title().trim());
        work.setCover(dto.cover());
        work.setSummary(dto.summary());
        work.setDescription(dto.description());

        boolean wantRepresentative = Boolean.TRUE.equals(dto.representative());
        if (wantRepresentative) {
            // 一人一件代表作：先撤掉旧的，再立新的，否则列表里会出现并列多件
            workRepository.clearRepresentative(work.getInheritorId());
        }
        work.setRepresentative(wantRepresentative);
    }

    private PageResult<WorkListVO> pageOf(Specification<Work> spec, int page, int size, Sort sort) {
        Page<Work> result = workRepository.findAll(spec, PageRequests.of(page, size, sort));
        List<Work> works = result.getContent();

        Map<Long, String> projectNames = loadProjectNames(works.stream()
                .map(Work::getProjectId).filter(Objects::nonNull).distinct().toList());
        Map<Long, String> inheritorNames = loadInheritorNames(works.stream()
                .map(Work::getInheritorId).distinct().toList());

        List<WorkListVO> records = works.stream()
                .map(work -> WorkListVO.of(work,
                        // projectId 可空（个人创作），这里必须先判空：
                        // 不可变 Map（Map.of）连 get(null) 都会抛 NPE
                        work.getProjectId() == null ? null : projectNames.get(work.getProjectId()),
                        inheritorNames.get(work.getInheritorId())))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    private Specification<Work> buildSpec(Long projectId, Long inheritorId,
                                          AuditStatus auditStatus, String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (projectId != null) {
                predicates.add(cb.equal(root.get("projectId"), projectId));
            }
            if (inheritorId != null) {
                predicates.add(cb.equal(root.get("inheritorId"), inheritorId));
            }
            if (auditStatus != null) {
                predicates.add(cb.equal(root.get("auditStatus"), auditStatus));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private WorkDetailVO assemble(Work work) {
        String projectName = work.getProjectId() == null ? null
                : projectRepository.findById(work.getProjectId())
                .map(HeritageProject::getName).orElse(null);

        InheritorBriefVO inheritor = inheritorProfileRepository.findById(work.getInheritorId())
                .map(InheritorBriefVO::from).orElse(null);

        List<WorkImageVO> images = workImageRepository
                .findByWorkIdOrderBySortOrderAscIdAsc(work.getId())
                .stream().map(WorkImageVO::from).toList();

        List<WorkHotspotVO> hotspots = workHotspotRepository
                .findByWorkIdOrderBySortOrderAscIdAsc(work.getId())
                .stream().map(WorkHotspotVO::from).toList();

        return WorkDetailVO.of(work, projectName, inheritor, images, hotspots);
    }

    private Map<Long, String> loadProjectNames(Collection<Long> projectIds) {
        Map<Long, String> names = new HashMap<>();
        if (projectIds.isEmpty()) {
            return names;
        }
        for (HeritageProject project : projectRepository.findAllById(projectIds)) {
            names.put(project.getId(), project.getName());
        }
        return names;
    }

    private Map<Long, String> loadInheritorNames(Collection<Long> inheritorIds) {
        if (inheritorIds.isEmpty()) {
            return new HashMap<>();
        }
        return inheritorProfileRepository.findAllById(inheritorIds).stream()
                .collect(Collectors.toMap(InheritorProfile::getId,
                        InheritorProfile::getRealName, (a, b) -> a));
    }
}
