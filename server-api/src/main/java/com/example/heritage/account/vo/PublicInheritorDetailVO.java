package com.example.heritage.account.vo;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.heritage.vo.ProjectListVO;
import com.example.heritage.lineage.vo.LineageGraphVO;
import com.example.heritage.work.vo.WorkListVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 前台传承人详情。
 *
 * <p>一次带出四块内容：档案、关联项目、代表作（最多 6 件）、一层师承。
 * 详情页本来就是"关于这个人的全部"，分成四个请求会让页面自上而下逐块跳动。</p>
 *
 * <p>不返回出生日期：档案里那是审核用的隐私字段，前台只需要"从艺 40 年"这类概览。</p>
 */
@Schema(description = "前台传承人详情")
public record PublicInheritorDetailVO(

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

        @Schema(description = "从艺经历")
        String bio,

        @Schema(description = "荣誉")
        String honors,

        @Schema(description = "领域标签码", example = "[\"EMBROIDERY\"]")
        List<String> fieldCodes,

        @Schema(description = "已发布的项目")
        List<ProjectListVO> projects,

        @Schema(description = "已通过审核的作品，最多 6 件")
        List<WorkListVO> works,

        @Schema(description = "已通过审核的作品总数", example = "2")
        long workCount,

        @Schema(description = "一层师承：直接师父与直接徒弟")
        LineageGraphVO lineage
) {

    public static PublicInheritorDetailVO of(InheritorProfile profile, List<String> fieldCodes,
                                             List<ProjectListVO> projects, List<WorkListVO> works,
                                             long workCount, LineageGraphVO lineage) {
        return new PublicInheritorDetailVO(profile.getId(), profile.getRealName(), profile.getStyleSchool(),
                profile.getAvatar(), profile.getRegionCode(), profile.getPracticeYears(), profile.getBio(),
                profile.getHonors(), fieldCodes, projects, works, workCount, lineage);
    }
}
