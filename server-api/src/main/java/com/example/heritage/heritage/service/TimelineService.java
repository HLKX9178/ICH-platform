package com.example.heritage.heritage.service;

import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.heritage.dto.TimelineEventDTO;
import com.example.heritage.heritage.dto.TimelineSaveDTO;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.entity.ProjectTimelineEvent;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.heritage.repository.ProjectTimelineRepository;
import com.example.heritage.heritage.vo.TimelineVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 项目时空卡：时间轴节点的读与整组保存。
 *
 * <p>单独成一个 Service 而不并进 {@code ProjectService}：两者的读写频率与权限都不同，
 * 前台读时间轴是高频公开请求，后台整组保存是低频管理动作，混在一起会让
 * ProjectService 继续膨胀（它已经有分页、详情、媒体、关联传承人四组方法）。</p>
 *
 * <p>可见性规则与项目详情一致：前台只放行 {@code PUBLISHED}，其余状态一律 404。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TimelineService {

    private final HeritageProjectRepository projectRepository;
    private final ProjectTimelineRepository timelineRepository;

    /** 前台读：未发布视为不存在 */
    @Transactional(readOnly = true)
    public TimelineVO publicTimeline(Long projectId) {
        HeritageProject project = requireProject(projectId);
        if (project.getPublishStatus() != PublishStatus.PUBLISHED) {
            throw BizException.of(ErrorCode.NOT_FOUND, "项目不存在");
        }
        return TimelineVO.of(project, timelineRepository.findByProjectIdOrderBySortOrderAscIdAsc(projectId));
    }

    /** 后台读：草稿也要能编辑时间轴，因此不判发布状态 */
    @Transactional(readOnly = true)
    public TimelineVO adminTimeline(Long projectId) {
        HeritageProject project = requireProject(projectId);
        return TimelineVO.of(project, timelineRepository.findByProjectIdOrderBySortOrderAscIdAsc(projectId));
    }

    /**
     * 整组覆盖式保存。
     *
     * <p>先删后插而不是逐条比对：节点只有几个，diff 的代码量与出错面都比直接替换大；
     * 且节点的"身份"本来就是位置（第几段），不是稳定的业务主键。
     * 删除与插入在同一事务内，中途失败会整体回滚，不会留下"删了旧的但没写新的"。</p>
     */
    @Transactional
    public TimelineVO save(Long projectId, TimelineSaveDTO dto) {
        HeritageProject project = requireProject(projectId);
        timelineRepository.deleteByProjectId(projectId);

        List<TimelineEventDTO> items = dto.items() == null ? List.of() : dto.items();
        List<ProjectTimelineEvent> entities = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            TimelineEventDTO item = items.get(index);
            ProjectTimelineEvent entity = new ProjectTimelineEvent();
            entity.setProjectId(projectId);
            entity.setEra(item.era().trim());
            entity.setYearLabel(trimToNull(item.yearLabel()));
            entity.setTitle(item.title().trim());
            entity.setDescription(trimToNull(item.description()));
            entity.setLng(item.lng());
            entity.setLat(item.lat());
            entity.setImageUrl(trimToNull(item.imageUrl()));
            // 不填排序就按提交顺序，避免"全是 0"导致顺序随机
            entity.setSortOrder(item.sortOrder() != null ? item.sortOrder() : index);
            entities.add(entity);
        }
        List<ProjectTimelineEvent> saved = timelineRepository.saveAll(entities);
        // 回显按最终顺序给，前端保存后不必再拉一次
        List<ProjectTimelineEvent> ordered = saved.stream()
                .sorted(Comparator.comparing(ProjectTimelineEvent::getSortOrder)
                        .thenComparing(ProjectTimelineEvent::getId))
                .toList();

        log.info("项目时间轴已更新 project={} events={}", projectId, ordered.size());
        return TimelineVO.of(project, ordered);
    }

    private HeritageProject requireProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "项目不存在"));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
