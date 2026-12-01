package com.modulythe.framework.domain.common.pagination;

import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;

import java.util.Objects;

/**
 * A page request.
 *
 * @param pageNumber   the 0-based page number
 * @param itemsPerPage the page size
 * @param sort         the sorting criteria, possibly empty
 */
public record PageableModel(int pageNumber, int itemsPerPage, SortModel sort) {

    /**
     * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if the page number is negative or the
     *                           page size is not positive
     */
    public PageableModel {
        requireValidPage(pageNumber, itemsPerPage);
        Objects.requireNonNull(sort, "sort must not be null");
    }

    public PageableModel(int pageNumber, int itemsPerPage) {
        this(pageNumber, itemsPerPage, SortModel.empty());
    }

    static void requireValidPage(int pageNumber, int itemsPerPage) {
        if (pageNumber < 0) {
            throw BusinessException.of(ErrorCategory.VALIDATION, "PAGE_NUMBER_INVALID",
                    "Page number must be greater than or equal to 0");
        }
        if (itemsPerPage < 1) {
            throw BusinessException.of(ErrorCategory.VALIDATION, "PAGE_SIZE_INVALID",
                    "Page size must be greater than 0");
        }
    }
}
