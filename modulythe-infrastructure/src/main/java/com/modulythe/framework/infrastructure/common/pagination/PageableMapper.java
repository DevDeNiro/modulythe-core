package com.modulythe.framework.infrastructure.common.pagination;

import com.modulythe.framework.domain.common.pagination.PageableModel;
import com.modulythe.framework.domain.common.pagination.SortModel;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Objects;

/**
 * Maps the domain pagination models to their Spring Data equivalents.
 */
public final class PageableMapper {

    private PageableMapper() {
    }

    /**
     * @return the matching {@link Pageable}, or {@link Pageable#unpaged()} when {@code pageableModel} is null
     */
    public static Pageable toSpringPageable(@Nullable PageableModel pageableModel) {
        if (Objects.isNull(pageableModel)) {
            return Pageable.unpaged();
        }
        return PageRequest.of(pageableModel.pageNumber(), pageableModel.itemsPerPage(),
                toSpringSort(pageableModel.sort()));
    }

    /**
     * @return the matching {@link Sort}, or {@link Sort#unsorted()} when {@code sortModel} is null or empty
     */
    public static Sort toSpringSort(@Nullable SortModel sortModel) {
        if (Objects.isNull(sortModel) || sortModel.isEmpty()) {
            return Sort.unsorted();
        }
        return Sort.by(sortModel.orders().stream()
                .map(order -> new Sort.Order(Sort.Direction.valueOf(order.direction().name()), order.property()))
                .toList());
    }
}
