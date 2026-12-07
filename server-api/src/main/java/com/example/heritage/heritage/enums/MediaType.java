package com.example.heritage.heritage.enums;

/**
 * 项目媒体类型。
 *
 * <p>与上传白名单对应：IMAGE → jpg/png/webp，VIDEO → mp4，AUDIO → mp3。
 * 校验在上传接口做，这里只决定前端用哪种播放器渲染。</p>
 */
public enum MediaType {
    IMAGE,
    VIDEO,
    AUDIO
}
