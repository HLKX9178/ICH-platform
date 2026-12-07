package com.example.heritage.account.vo;

import com.example.heritage.account.entity.UserProfile;
import com.example.heritage.common.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 个人资料。
 *
 * <p>只回资料字段，不回密码、状态、角色——那些属于账号，由 {@code /auth/me} 提供，
 * 两个接口职责分开，前端也就不用每次改昵称都带上角色信息。</p>
 */
@Schema(description = "个人资料")
public record ProfileVO(

        @Schema(description = "昵称", example = "演示用户")
        String nickname,

        @Schema(description = "头像相对路径")
        String avatar,

        @Schema(description = "手机号", example = "13800138000")
        String phone,

        @Schema(description = "邮箱", example = "user@example.com")
        String email,

        @Schema(description = "性别", example = "UNKNOWN")
        Gender gender,

        @Schema(description = "地区编码", example = "330100")
        String regionCode
) {

    public static ProfileVO from(UserProfile profile) {
        if (profile == null) {
            // 注册时资料行可能尚未创建，返回空对象而不是 404：
            // 前端渲染表单时不必区分"没有资料"和"资料为空"
            return new ProfileVO(null, null, null, null, null, null);
        }
        return new ProfileVO(profile.getNickname(), profile.getAvatar(), profile.getPhone(),
                profile.getEmail(), profile.getGender(), profile.getRegionCode());
    }
}
