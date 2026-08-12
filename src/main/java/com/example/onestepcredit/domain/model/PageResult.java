package com.example.onestepcredit.domain.model;

import java.util.List;

public record PageResult<T>(
        List<T> items,
        int page,
        int pageSize,
        long total,
        int totalPages
) {
    public PageResult {
        items = items == null ? List.of() : List.copyOf(items);
    }

    public static <T> PageResult<T> of(List<T> items, int page, int pageSize, long total) {
        int totalPages = pageSize <= 0 ? 1 : (int) Math.max(1, Math.ceil((double) total / pageSize));
        return new PageResult<>(items, page, pageSize, total, totalPages);
    }

    public static <T> PageResult<T> empty(int page, int pageSize) {
        return new PageResult<>(List.of(), page, pageSize, 0L, 1);
    }
}
