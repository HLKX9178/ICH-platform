package com.example.heritage.work.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 作品图集整组保存。
 *
 * <p>整组替换而不是逐条增删：图片顺序本身就是内容（正面/背面/细节），
 * 逐条接口需要前端自己维护"新增哪张、删哪张、谁排第几"，反而更容易错。</p>
 */
@Schema(description = "作品图集保存")
public record WorkImageSaveDTO(

        @Schema(description = "图片列表，顺序即展示顺序；传空数组表示清空")
        @Valid
        List<Item> items
) {

    @Schema(description = "单张图片")
    public record Item(

            @Schema(description = "图片地址", example = "/files/demo/work-suxiu-cat-1.jpg",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank(message = "图片地址不能为空")
            @Size(max = 500, message = "图片地址最多 500 字符")
            String url,

            @Schema(description = "图片说明", example = "正面·卧猫")
            @Size(max = 100, message = "图片说明最多 100 字")
            String caption,

            @Schema(description = "排序值，不传则按数组下标", example = "0")
            Integer sortOrder
    ) {
    }
}
