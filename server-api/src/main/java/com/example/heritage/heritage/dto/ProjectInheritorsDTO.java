package com.example.heritage.heritage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 整组保存项目关联的传承人。
 *
 * <p>传 `inheritor_profile.id` 而不是账号 ID：两者是不同的自增序列，
 * 传错不会报错，只会在详情页里显示成另一个人的名字。</p>
 */
@Schema(description = "整组保存项目关联传承人")
public record ProjectInheritorsDTO(

        @Schema(description = "传承人档案 ID 列表，顺序即展示顺序；传空数组表示解除全部关联")
        @Size(max = 50, message = "单个项目最多关联 50 位传承人")
        List<Long> inheritorIds
) {
}
