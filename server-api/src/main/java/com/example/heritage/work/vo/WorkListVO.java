package com.example.heritage.work.vo;

import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.work.entity.Work;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 作品列表项，前台、工作台、后台共用。
 *
 * <p>带上 {@code auditStatus}：前台拿到的永远是 PASSED，多这一个字段不会误导；
 * 而后台与工作台正需要它。为三种场景各写一个 VO 会带来三份几乎相同的代码，
 * 收益还不如一份注释说明。</p>
 */
@Schema(description = "作品列表项")
public record WorkListVO(

        @Schema(description = "作品 ID", example = "1")
        Long id,

        @Schema(description = "标题", example = "双面绣·猫")
        String title,

        @Schema(description = "封面图")
        String cover,

        @Schema(description = "一句话简介")
        String summary,

        @Schema(description = "所属项目 ID", example = "1")
        Long projectId,

        @Schema(description = "所属项目名称", example = "苏绣")
        String projectName,

        @Schema(description = "作者档案 ID", example = "1")
        Long inheritorId,

        @Schema(description = "作者姓名", example = "陈守拙")
        String inheritorName,

        @Schema(description = "是否代表作", example = "true")
        Boolean representative,

        @Schema(description = "审核状态", example = "PASSED")
        AuditStatus auditStatus,

        @Schema(description = "浏览量", example = "12")
        Integer viewCount,

        @Schema(description = "提交时间", example = "2026-12-07T17:20:00+08:00")
        Instant createdAt
) {

    public static WorkListVO of(Work work, String projectName, String inheritorName) {
        return new WorkListVO(work.getId(), work.getTitle(), work.getCover(), work.getSummary(),
                work.getProjectId(), projectName, work.getInheritorId(), inheritorName,
                work.getRepresentative(), work.getAuditStatus(), work.getViewCount(), work.getCreatedAt());
    }
}
