package com.example.heritage.heritage.vo;

import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.entity.ProjectTimelineEvent;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * 项目时空卡。
 *
 * <p>{@code origin} 单独给一份，前端不用再调详情接口：地图要先定位到起源地，
 * 再看时间轴。{@code events} 为空时整块隐藏，不要渲染一个空地图。</p>
 */
@Schema(description = "项目时空卡")
public record TimelineVO(

        @Schema(description = "起源地信息")
        Origin origin,

        @Schema(description = "时间轴节点，按 sortOrder 升序")
        List<Event> events
) {

    @Schema(description = "起源地")
    public record Origin(
            @Schema(description = "行政区划编码", example = "320500") String regionCode,
            @Schema(description = "经度，GCJ-02", example = "120.585300") BigDecimal lng,
            @Schema(description = "纬度，GCJ-02", example = "31.298900") BigDecimal lat,
            @Schema(description = "起源年代", example = "宋代") String era
    ) {
    }

    @Schema(description = "时间轴节点")
    public record Event(
            @Schema(description = "节点 ID", example = "1") Long id,
            @Schema(description = "年代分组", example = "宋代") String era,
            @Schema(description = "年份文案", example = "约 1086 年") String yearLabel,
            @Schema(description = "标题", example = "双面绣雏形出现") String title,
            @Schema(description = "描述") String description,
            @Schema(description = "经度；为空时用 origin 的坐标", example = "120.585300") BigDecimal lng,
            @Schema(description = "纬度；为空时用 origin 的坐标", example = "31.298900") BigDecimal lat,
            @Schema(description = "配图", example = "/files/demo/timeline-suxiu-1.jpg") String imageUrl,
            @Schema(description = "排序值", example = "0") Integer sortOrder
    ) {

        public static Event from(ProjectTimelineEvent entity) {
            return new Event(entity.getId(), entity.getEra(), entity.getYearLabel(), entity.getTitle(),
                    entity.getDescription(), entity.getLng(), entity.getLat(), entity.getImageUrl(),
                    entity.getSortOrder());
        }
    }

    public static TimelineVO of(HeritageProject project, List<ProjectTimelineEvent> events) {
        Origin origin = originOf(project);
        return new TimelineVO(origin, events.stream().map(Event::from).toList());
    }

    /**
     * 起源地全部为空时返回 {@code null}，而不是一个 {@code {}}。
     *
     * <p>全局 `non_null` 会把 null 字段整个省掉，前端看到的是"没有 origin 这个键"；
     * 返回空对象则要求前端再判四个字段是否都为空，容易漏判而把地图中心定到 (0,0)。
     * 项目未填起源地是正常状态（草稿录入中），不应当成异常。</p>
     */
    private static Origin originOf(HeritageProject project) {
        boolean empty = project.getRegionCode() == null && project.getOriginLng() == null
                && project.getOriginLat() == null && project.getOriginEra() == null;
        return empty ? null : new Origin(project.getRegionCode(), project.getOriginLng(),
                project.getOriginLat(), project.getOriginEra());
    }
}
