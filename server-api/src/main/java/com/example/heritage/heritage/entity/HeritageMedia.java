package com.example.heritage.heritage.entity;

import com.example.heritage.common.entity.BaseEntity;
import com.example.heritage.heritage.enums.MediaType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 项目媒体（图片 / 视频 / 音频）。
 *
 * <p>只存相对路径，前端拼域名：换 CDN 或换域名时不用改数据。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "heritage_media")
public class HeritageMedia extends BaseEntity {

    @Column(nullable = false)
    private Long projectId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MediaType mediaType;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(length = 100)
    private String title;

    @Column(nullable = false)
    private Integer sortOrder = 0;
}
