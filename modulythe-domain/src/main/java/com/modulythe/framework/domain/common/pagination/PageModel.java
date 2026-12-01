package com.modulythe.framework.domain.common.pagination;

import java.util.List;
import java.util.function.Function;

/**
 * A page of results. A page beyond the last one is valid and simply has no items.
 *
 * @param items        the items of this page
 * @param pageNumber   the 0-based page number
 * @param itemsPerPage the page size
 * @param totalItems   the total number of items across all pages
 * @param <T>          the item type
 */
public record PageModel<T>(List<T> items, int pageNumber, int itemsPerPage, long totalItems) {

    public PageModel {
        items = List.copyOf(items);
        PageableModel.requireValidPage(pageNumber, itemsPerPage);
        if (totalItems < 0) {
            throw new IllegalArgumentException("totalItems must be greater than or equal to 0");
        }
    }

    public static <T> PageModel<T> of(List<T> items, PageableModel pageable, long totalItems) {
        return new PageModel<>(items, pageable.pageNumber(), pageable.itemsPerPage(), totalItems);
    }

    public int getNumberOfPages() {
        return (int) ((totalItems + itemsPerPage - 1) / itemsPerPage);
    }

    public boolean isFirst() {
        return pageNumber == 0;
    }

    public boolean isLast() {
        return pageNumber + 1 >= getNumberOfPages();
    }

    /**
     * Returns the same page with each item transformed, e.g. from a domain object to a DTO.
     */
    public <R> PageModel<R> map(Function<? super T, ? extends R> mapper) {
        return new PageModel<>(items.stream().<R>map(mapper).toList(), pageNumber, itemsPerPage, totalItems);
    }
}
