package com.example.heritage.interaction.vo;

import com.example.heritage.interaction.entity.Comment;
import com.example.heritage.interaction.enums.BusinessType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 评论。
 *
 * <p>{@code mine} 由服务端算：前端据此决定显示不显示删除按钮。
 * 让前端拿 accountId 跟登录态里的 ID 比对也能做，但登录态里未必有账号 ID，
 * 而且规则分散在两处容易不一致。</p>
 *
 * <p>{@code violation} 只在"我的评论"和后台出现：前台列表里违规评论整条不返回，
 * 所以前台拿到的一定是 false。</p>
 */
@Schema(description = "评论")
public record CommentVO(

        @Schema(description = "评论 ID", example = "1")
        Long id,

        @Schema(description = "评论对象类型", example = "PROJECT")
        BusinessType businessType,

        @Schema(description = "评论对象类型中文", example = "非遗项目")
        String businessTypeLabel,

        @Schema(description = "评论对象 ID", example = "1")
        Long businessId,

        @Schema(description = "评论对象标题；仅我的评论与后台列表填充", example = "苏绣")
        String businessTitle,

        @Schema(description = "评论人账号 ID", example = "3")
        Long accountId,

        @Schema(description = "评论人显示名（昵称 > 用户名）", example = "演示用户")
        String accountName,

        @Schema(description = "评论人头像")
        String avatar,

        @Schema(description = "评论内容", example = "双面绣的针脚真的看不到")
        String content,

        @Schema(description = "是否被判违规", example = "false")
        boolean violation,

        @Schema(description = "违规说明；仅违规时有值", example = "评论含站外联系方式")
        String violationReason,

        @Schema(description = "是否本人发表", example = "true")
        boolean mine,

        @Schema(description = "发表时间", example = "2026-12-07T18:00:00+08:00")
        Instant createdAt
) {

    public static CommentVO of(Comment comment, String accountName, String avatar,
                               String businessTitle, Long currentAccountId) {
        return new CommentVO(comment.getId(), comment.getBusinessType(),
                comment.getBusinessType().label(), comment.getBusinessId(), businessTitle,
                comment.getAccountId(), accountName, avatar, comment.getContent(),
                Boolean.TRUE.equals(comment.getViolation()), comment.getViolationReason(),
                comment.getAccountId().equals(currentAccountId), comment.getCreatedAt());
    }
}
