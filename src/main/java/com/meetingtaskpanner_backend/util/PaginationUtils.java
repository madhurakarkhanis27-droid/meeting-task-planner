package com.meetingtaskpanner_backend.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PaginationUtils {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private PaginationUtils() {
    }

    public static Pageable createPageable(int page, int size) {
        return createPageable(page, size, null, Sort.Direction.ASC);
    }

    public static Pageable createPageable(int page, int size, String sortBy, Sort.Direction direction) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        if (sortBy == null || sortBy.isBlank()) {
            return PageRequest.of(safePage, safeSize);
        }

        Sort.Direction safeDirection = direction == null ? Sort.Direction.ASC : direction;
        return PageRequest.of(safePage, safeSize, Sort.by(safeDirection, sortBy));
    }
}
