package com.example.onestepcredit.infrastructure.adapter.in.rest.dto;

import com.example.onestepcredit.domain.model.PageResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.function.Function;

@Schema(description = "Pagina de resultados")
public record PagedResponse<T>(
        List<T> items,
        int page,
        int pageSize,
        long total,
        int totalPages
) {
    public static <D, R> PagedResponse<R> from(PageResult<D> result, Function<D, R> mapper) {
        return new PagedResponse<>(
                result.items().stream().map(mapper).toList(),
                result.page(),
                result.pageSize(),
                result.total(),
                result.totalPages()
        );
    }
}
