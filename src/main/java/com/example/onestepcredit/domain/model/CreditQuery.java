package com.example.onestepcredit.domain.model;

public record CreditQuery(
        String search,
        CreditSortField sortBy,
        SortDirection sortDirection,
        int page,
        int pageSize
) {
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    public CreditQuery {
        search = (search == null || search.isBlank()) ? null : search.strip();
        sortBy = sortBy == null ? CreditSortField.CREATED_AT : sortBy;
        sortDirection = sortDirection == null ? SortDirection.DESC : sortDirection;
        page = Math.max(page, 1);
        pageSize = pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
    }

    public boolean hasSearch() {
        return search != null;
    }

    public int zeroBasedPage() {
        return page - 1;
    }
}
