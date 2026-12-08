package com.example.heritage.ai.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 拍图识别结果。
 *
 * <p>{@code confidence} 是模型自评，不是校准过的概率，界面上必须带"AI 识别，仅供参考"。
 * 离线模式下它是 0 且 {@code degraded} 为 true。</p>
 */
@Schema(description = "拍图识别结果")
public record IdentifyVO(

        @Schema(description = "本次识别创建的会话 ID", example = "101")
        Long sessionId,

        @Schema(description = "本次识别的消息 ID", example = "9001")
        Long messageId,

        @Schema(description = "结构化识别结果")
        Item result,

        @Schema(description = "站内相关：项目 / 传承人 / 同款文创")
        Related related,

        @Schema(description = "是否处于降级（未配置视觉模型或解析失败）", example = "false")
        boolean degraded,

        @Schema(description = "运行模式", example = "remote")
        String mode
) {

    @Schema(description = "识别出来的物件")
    public record Item(
            @Schema(description = "非遗类别", example = "传统美术") String category,
            @Schema(description = "纹样 / 工艺名", example = "缠枝莲纹") String name,
            @Schema(description = "寓意", example = "生生不息、清廉吉祥") String meaning,
            @Schema(description = "年代", example = "明清") String era,
            @Schema(description = "模型自评置信度，0-1", example = "0.82") double confidence,
            @Schema(description = "标签") List<String> tags) {
    }

    @Schema(description = "站内相关内容")
    public record Related(
            @Schema(description = "相关项目") List<Link> projects,
            @Schema(description = "相关传承人") List<Link> inheritors,
            @Schema(description = "相关文创") List<Link> products) {
    }

    @Schema(description = "一条站内链接")
    public record Link(
            @Schema(description = "对象 ID") Long id,
            @Schema(description = "标题") String title,
            @Schema(description = "对象类型") String type) {
    }
}
