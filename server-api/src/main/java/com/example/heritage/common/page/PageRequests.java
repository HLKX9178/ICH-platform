package com.example.heritage.common.page;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * 分页入参的统一收敛点。
 *
 * <p>{@code size} 超过 100 时截断而不是报错：前端传错参数不该让用户看到 400，
 * 但也不能让它拖垮数据库——所以截断并 warn，事后能在日志里发现并修前端。</p>
 *
 * <p>对外 {@code page} 从 1 开始，对内 {@link PageRequest} 从 0 开始，
 * 转换只在这里做一次，避免各模块各写一遍 ±1 导致差一页。</p>
 */
@Slf4j
public final class PageRequests {

    public static final int MAX_SIZE = 100;
    public static final int DEFAULT_SIZE = 10;
    public static final int DEFAULT_PAGE = 1;

    private PageRequests() {
    }

    public static PageRequest of(int page, int size, Sort sort) {
        int safePage = page < 1 ? DEFAULT_PAGE : page;
        int safeSize = size <= 0 ? DEFAULT_SIZE : size;
        if (safeSize > MAX_SIZE) {
            log.warn("分页 size 超过上限，已截断：requested={} max={}", size, MAX_SIZE);
            safeSize = MAX_SIZE;
        }
        return PageRequest.of(safePage - 1, safeSize, sort);
    }

    public static PageRequest of(int page, int size) {
        return of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    }
}
