package com.example.heritage.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 资讯新增 / 修改。
 *
 * <p>不含发布状态：发布与下架走独立的 {@code /status} 接口。
 * 若混在编辑表单里，一次保存会同时改内容与可见性，运营改错一个字就可能让文章下线。</p>
 */
@Schema(description = "资讯保存")
public record ArticleSaveDTO(

        @Schema(description = "标题", example = "苏绣入选国家级非遗代表性项目名录",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请填写标题")
        @Size(max = 150, message = "标题最多 150 字")
        String title,

        @Schema(description = "封面图地址")
        @Size(max = 255, message = "封面地址最多 255 字符")
        String cover,

        @Schema(description = "摘要，列表卡片显示")
        @Size(max = 500, message = "摘要最多 500 字")
        String summary,

        @Schema(description = "富文本正文")
        @Size(max = 50000, message = "正文最多 50000 字")
        String content,

        @Schema(description = "视频地址，可为空")
        @Size(max = 255, message = "视频地址最多 255 字符")
        String videoUrl,

        @Schema(description = "作者署名")
        @Size(max = 50, message = "作者最多 50 字")
        String author,

        @Schema(description = "来源")
        @Size(max = 100, message = "来源最多 100 字")
        String source,

        @Schema(description = "关联非遗项目 ID，可为空")
        Long projectId,

        @Schema(description = "是否置顶", example = "false")
        Boolean top,

        @Schema(description = "排序值，越小越靠前", example = "0")
        Integer sortOrder
) {
}
