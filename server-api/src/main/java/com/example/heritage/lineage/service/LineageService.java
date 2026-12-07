package com.example.heritage.lineage.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.lineage.dto.LineageSaveDTO;
import com.example.heritage.lineage.entity.LineageRelation;
import com.example.heritage.lineage.repository.LineageRelationRepository;
import com.example.heritage.lineage.vo.LineageGraphVO;
import com.example.heritage.lineage.vo.LineageLinkVO;
import com.example.heritage.lineage.vo.LineageNodeVO;
import com.example.heritage.lineage.vo.LineageRelationVO;
import com.example.heritage.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 师承谱系：星图数据、关系登记与环检测。
 *
 * <p>三条规则构成了这个模块的全部复杂度：</p>
 * <ol>
 *   <li><b>不能自环</b>：数据库 check 约束兜底，应用层给出可读提示；</li>
 *   <li><b>不能成环</b>：A→B→C 之后再加 C→A 会让星图出现无限递归的回路，
 *       必须在写入前用递归查询判定；</li>
 *   <li><b>只展示已通过审核的传承人</b>：未审核的档案出现在星图上，
 *       等于把后台待审数据公开了。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LineageService {

    /** 星图最多展开四层：再深就不是"谱系"而是"整个门派"，图上也没法看 */
    private static final int MAX_DEPTH = 4;
    private static final int DEFAULT_DEPTH = 2;

    private final LineageRelationRepository lineageRelationRepository;
    private final InheritorProfileRepository inheritorProfileRepository;

    // ---------------------------------------------------------------
    // 查询
    // ---------------------------------------------------------------

    /** 前台星图：中心必须是通过审核的传承人。 */
    @Transactional(readOnly = true)
    public LineageGraphVO publicGraph(Long centerId, Integer depth) {
        InheritorProfile center = inheritorProfileRepository.findById(centerId)
                .filter(profile -> profile.getAuditStatus() == AuditStatus.PASSED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "传承人不存在或尚未通过审核"));
        return graphOf(center, depth, true);
    }

    /**
     * 工作台视角：只展开一层，且包含自己。
     *
     * <p>传承人关心的是"我师从谁、我收过谁"，把隔代的人也画进来反而看不清。
     * 自己不要求已通过审核——否则刚注册的传承人打开工作台是空白，会以为功能坏了。</p>
     */
    @Transactional(readOnly = true)
    public LineageGraphVO mine() {
        InheritorProfile profile = inheritorProfileRepository
                .findByAccountId(SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "尚未提交传承人入驻申请"));
        return graphOf(profile, 1, false);
    }

    @Transactional(readOnly = true)
    public PageResult<LineageRelationVO> page(Long masterId, Long apprenticeId, int page, int size) {
        Specification<LineageRelation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (masterId != null) {
                predicates.add(cb.equal(root.get("masterId"), masterId));
            }
            if (apprenticeId != null) {
                predicates.add(cb.equal(root.get("apprenticeId"), apprenticeId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<LineageRelation> result = lineageRelationRepository.findAll(spec,
                PageRequests.of(page, size, Sort.by(Sort.Direction.DESC, "id")));

        Set<Long> ids = new HashSet<>();
        result.getContent().forEach(relation -> {
            ids.add(relation.getMasterId());
            ids.add(relation.getApprenticeId());
        });
        Map<Long, String> names = loadNames(ids);

        List<LineageRelationVO> records = result.getContent().stream()
                .map(relation -> LineageRelationVO.of(relation,
                        names.get(relation.getMasterId()), names.get(relation.getApprenticeId())))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    // ---------------------------------------------------------------
    // 写入
    // ---------------------------------------------------------------

    /**
     * 登记师承关系。
     *
     * <p>校验顺序有意为之：先做不查库的判断（自环、重复），再做最贵的成环判定。
     * 反过来的话，每次重复提交都要跑一次递归查询。</p>
     */
    @Transactional
    public LineageRelationVO create(LineageSaveDTO dto) {
        if (Objects.equals(dto.masterId(), dto.apprenticeId())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "师父与徒弟不能是同一人");
        }
        InheritorProfile master = requirePassedProfile(dto.masterId(), "师父");
        InheritorProfile apprentice = requirePassedProfile(dto.apprenticeId(), "徒弟");

        if (lineageRelationRepository.existsByMasterIdAndApprenticeId(dto.masterId(), dto.apprenticeId())) {
            throw BizException.of(ErrorCode.DUPLICATE_DATA, "该师承关系已存在");
        }
        if (lineageRelationRepository.wouldCreateCycle(dto.masterId(), dto.apprenticeId())) {
            log.warn("拒绝成环的师承关系 master={} apprentice={}", dto.masterId(), dto.apprenticeId());
            throw BizException.of(ErrorCode.LINEAGE_CYCLE,
                    "该关系会让师承形成环：" + master.getRealName() + " 已在 " + apprentice.getRealName() + " 的师门之下");
        }

        LineageRelation relation = new LineageRelation();
        relation.setMasterId(dto.masterId());
        relation.setApprenticeId(dto.apprenticeId());
        relation.setStartYear(dto.startYear());
        relation.setRelationNote(dto.relationNote());
        lineageRelationRepository.save(relation);

        log.info("登记师承关系 id={} {} → {}", relation.getId(),
                master.getRealName(), apprentice.getRealName());
        return LineageRelationVO.of(relation, master.getRealName(), apprentice.getRealName());
    }

    @Transactional
    public void delete(Long id) {
        LineageRelation relation = lineageRelationRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "师承关系不存在"));
        lineageRelationRepository.delete(relation);
        log.info("删除师承关系 id={} {} → {}", id, relation.getMasterId(), relation.getApprenticeId());
    }

    // ---------------------------------------------------------------
    // 内部
    // ---------------------------------------------------------------

    /**
     * 组装星图。
     *
     * @param onlyPassed 前台为 true（过滤未审核），工作台为 false（自己可能是待审状态）
     */
    private LineageGraphVO graphOf(InheritorProfile center, Integer depth, boolean onlyPassed) {
        int safeDepth = depth == null || depth < 1 ? DEFAULT_DEPTH : Math.min(depth, MAX_DEPTH);

        List<Long> relatedIds = lineageRelationRepository.findRelatedNodeIds(center.getId(), safeDepth);
        Map<Long, InheritorProfile> profiles = inheritorProfileRepository.findAllById(relatedIds).stream()
                .filter(profile -> !onlyPassed || profile.getAuditStatus() == AuditStatus.PASSED)
                .collect(Collectors.toMap(InheritorProfile::getId, profile -> profile, (a, b) -> a));
        // 中心节点必须在图里，否则前端拿不到"当前看的是谁"
        profiles.putIfAbsent(center.getId(), center);

        List<LineageRelation> relations = profiles.size() < 2
                ? List.of()
                : lineageRelationRepository.findWithin(profiles.keySet());

        List<LineageNodeVO> nodes = profiles.values().stream()
                .sorted(Comparator.comparing(InheritorProfile::getId))
                .map(LineageNodeVO::from)
                .toList();

        List<LineageLinkVO> links = relations.stream()
                .sorted(Comparator.comparing(LineageRelation::getId))
                .map(LineageLinkVO::from)
                .toList();

        List<LineageNodeVO> masters = relations.stream()
                .filter(relation -> Objects.equals(relation.getApprenticeId(), center.getId()))
                .map(relation -> profiles.get(relation.getMasterId()))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(InheritorProfile::getId))
                .map(LineageNodeVO::from)
                .toList();

        List<LineageNodeVO> apprentices = relations.stream()
                .filter(relation -> Objects.equals(relation.getMasterId(), center.getId()))
                .map(relation -> profiles.get(relation.getApprenticeId()))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(InheritorProfile::getId))
                .map(LineageNodeVO::from)
                .toList();

        return new LineageGraphVO(center.getId(), safeDepth, nodes, links, masters, apprentices);
    }

    private InheritorProfile requirePassedProfile(Long id, String role) {
        return inheritorProfileRepository.findById(id)
                .filter(profile -> profile.getAuditStatus() == AuditStatus.PASSED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, role + "不存在或尚未通过审核"));
    }

    private Map<Long, String> loadNames(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, String> names = new HashMap<>();
        for (InheritorProfile profile : inheritorProfileRepository.findAllById(ids)) {
            names.put(profile.getId(), profile.getRealName());
        }
        return names;
    }
}
