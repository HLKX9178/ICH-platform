package com.example.heritage.work.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 作品新增/修改入参。
 *
 * <p>{@code projectId} 可空：允许"个人创作"不挂任何项目。
 * 传入时必须真实存在，否则详情页的"所属项目"会指向空。</p>
 */
@Schema(description = "作品保存")
public record WorkSaveDTO(

        @Schema(description = "所属非遗项目 ID，可为空", example = "1")
        Long projectId,

        @Schema(description = "作品标题", example = "双面绣·猫", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "请填写作品标题")
        @Size(max = 100, message = "标题最多 100 字")
        String title,

        @Schema(description = "封面图地址", example = "/files/demo/work-suxiu-cat.jpg")
        @Size(max = 255, message = "封面地址最多 255 字符")
        String cover,

        @Schema(description = "一句话简介", example = "同一块底料两面异色，正反皆可观")
        @Size(max = 500, message = "简介最多 500 字")
        String summary,

        @Schema(description = "富文本正文")
        @Size(max = 20000, message = "正文最多 20000 字")
        String description,

        @Schema(description = "是否代表作；设为 true 时会自动取消该传承人原有的代表作", example = "true")
        Boolean representative
) {
}
