package com.modulythe.framework.domain.common.pagination;

import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * Sorting criteria of a page request, applied in order.
 *
 * @param orders the sort orders, possibly empty
 */
public record SortModel(List<Order> orders) {

    private static final SortModel EMPTY = new SortModel(List.of());

    public SortModel {
        orders = List.copyOf(orders);
    }

    public static SortModel empty() {
        return EMPTY;
    }

    public static SortModel by(String property, Direction direction) {
        return new SortModel(List.of(new Order(property, direction)));
    }

    public boolean isEmpty() {
        return orders.isEmpty();
    }

    public enum Direction {
        ASC,
        DESC
    }

    /**
     * @param property  the property to sort by
     * @param direction the sort direction
     */
    public record Order(String property, Direction direction) {

        /**
         * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if the property is blank
         */
        public Order {
            if (StringUtils.isBlank(property)) {
                throw BusinessException.of(ErrorCategory.VALIDATION, "SORT_PROPERTY_INVALID",
                        "Sort property must not be blank");
            }
            Objects.requireNonNull(direction, "direction must not be null");
        }
    }
}
