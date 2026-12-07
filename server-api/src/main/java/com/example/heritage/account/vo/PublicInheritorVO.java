package com.example.heritage.account.vo;

import com.example.heritage.account.entity.InheritorProfile;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 前台传承人列表项。
 *
 * <p>只给卡片需要的字段：一个列表页要渲染 10–20 张卡片，
 * 把从艺经历与荣誉都带上会让首屏响应体膨胀几倍，而这些内容只在详情页才看。</p>
 */
@Schema(description = "前台传承人列表项")
public record PublicInheritorVO(

        @Schema(description = "档案 ID", example = "1")
        Long id,

        @Schema(description = "真实姓名", example = "陈守拙")
        String realName,

        @Schema(description = "流派", example = "苏绣·平针")
        String styleSchool,

        @Schema(description = "头像")
        String avatar,

        @Schema(description = "地区编码", example = "320500")
        String regionCode,

        @Schema(description = "从艺年限", example = "40")
        Integer practiceYears,

        @Schema(description = "领域标签码", example = "[\"EMBROIDERY\"]")
        List<String> fieldCodes
) {

    public static PublicInheritorVO of(InheritorProfile profile, List<String> fieldCodes) {
        return new PublicInheritorVO(profile.getId(), profile.getRealName(), profile.getStyleSchool(),
                profile.getAvatar(), profile.getRegionCode(), profile.getPracticeYears(), fieldCodes);
    }
}
