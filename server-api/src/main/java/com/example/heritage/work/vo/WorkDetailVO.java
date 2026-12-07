package com.example.heritage.work.vo;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.heritage.vo.InheritorBriefVO;
import com.example.heritage.work.entity.Work;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * 作品详情。
 *
 * <p>图集与热点一次性带出，不让前端再打两个请求：详情页是成套展示的，
 * 分三次请求会出现"图先到、热点后到"的跳动。</p>
 */
@Schema(description = "作品详情")
public record WorkDetailVO(

        @Schema(description = "作品 ID", example = "1")
        Long id,

        @Schema(description = "标题", example = "双面绣·猫")
        String title,

        @Schema(description = "封面图")
        String cover,

        @Schema(description = "一句话简介")
        String summary,

        @Schema(description = "富文本正文")
        String description,

        @Schema(description = "是否代表作", example = "true")
        Boolean representative,

        @Schema(description = "审核状态", example = "PASSED")
        AuditStatus auditStatus,

        @Schema(description = "审核意见；驳回原因写在这里")
        String reviewComment,

        @Schema(description = "审核时间；未审核为 null", example = "2026-12-07T17:40:12+08:00")
        Instant reviewedAt,

        @Schema(description = "所属项目 ID", example = "1")
        Long projectId,

        @Schema(description = "所属项目名称", example = "苏绣")
        String projectName,

        @Schema(description = "作者")
        InheritorBriefVO inheritor,

        @Schema(description = "图集，按 sortOrder 升序")
        List<WorkImageVO> images,

        @Schema(description = "热点，按 sortOrder 升序")
        List<WorkHotspotVO> hotspots,

        @Schema(description = "浏览量", example = "12")
        Integer viewCount,

        @Schema(description = "提交时间", example = "2026-12-07T17:20:00+08:00")
        Instant createdAt,

        @Schema(description = "最后修改时间", example = "2026-12-07T17:20:00+08:00")
        Instant updatedAt
) {

    public static WorkDetailVO of(Work work, String projectName, InheritorBriefVO inheritor,
                                  List<WorkImageVO> images, List<WorkHotspotVO> hotspots) {
        return new WorkDetailVO(work.getId(), work.getTitle(), work.getCover(), work.getSummary(),
                work.getDescription(), work.getRepresentative(), work.getAuditStatus(),
                work.getReviewComment(), work.getReviewedAt(), work.getProjectId(), projectName, inheritor,
                images, hotspots, work.getViewCount(), work.getCreatedAt(), work.getUpdatedAt());
    }
}
