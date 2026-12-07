package com.example.heritage.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * 报名。
 *
 * <p>只收一句备注，不收姓名与手机号：报名人信息取自账号资料，
 * 让用户在报名表单里另填一份，就会出现"账号是张三、名单是李四"的对不上。</p>
 */
@Schema(description = "报名活动")
public record SignupDTO(

        @Schema(description = "备注，如饮食禁忌、随行人数", example = "希望安排靠窗位置")
        @Size(max = 200, message = "备注最多 200 字")
        String remark
) {
}
