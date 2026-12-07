package com.example.heritage.common.result;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 分页出参。
 *
 * <p>不直接返回 Spring 的 {@code Page}：它的 JSON 结构随版本变，
 * 还带着 {@code pageable}、{@code sort}、{@code first} 等前端用不到的字段，
 * 而且换 ORM 就会破契约。</p>
 *
 * <p>{@code page} 从 1 开始，与前端页码控件对齐。</p>
 */
public record PageResult<T>(List<T> records, long total, int page, int size) {

    public static <T> PageResult<T> of(Page<T> page) {
        return new PageResult<>(page.getContent(), page.getTotalElements(),
                page.getNumber() + 1, page.getSize());
    }

    public static <T> PageResult<T> of(List<T> records, long total, int page, int size) {
        return new PageResult<>(records, total, page, size);
    }

    public static <T> PageResult<T> empty(int page, int size) {
        return new PageResult<>(List.of(), 0L, page, size);
    }
}
