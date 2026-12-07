package com.example.heritage.interaction.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.interaction.enums.BusinessType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * 评论。本期只做一级。
 *
 * <p>{@code parentId} 与 {@code rootId} 保留但业务层强制写 null：
 * 降为一级是排期上的取舍，不是设计上认为二级没价值，
 * 以后要放开时只需改服务层的校验，表和查询都不用动。</p>
 *
 * <p>违规不做硬删：标记后前台整条过滤，后台仍可追溯"谁判的、为什么"。
 * 真正硬删只发生在作者自己删或管理员删这两种明确动作上。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "comment")
public class Comment extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_type", nullable = false, length = 20)
    private BusinessType businessType;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "root_id")
    private Long rootId;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(nullable = false)
    private Boolean violation = Boolean.FALSE;

    @Column(name = "violation_reason", length = 200)
    private String violationReason;

    @Column(name = "violated_by")
    private Long violatedBy;

    @Column(name = "violated_at")
    private Instant violatedAt;
}
