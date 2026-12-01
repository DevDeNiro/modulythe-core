package com.modulythe.framework.domain.common.pagination;

/**
 * Comparison applied by a {@link Filter}, with the number of values it expects.
 */
public enum FilterOperator {
    /**
     * Equal to the value.
     */
    EQUALS(1, 1),
    /**
     * Contains the text, ignoring case.
     */
    CONTAINS(1, 1),
    /**
     * Equal to one of the values.
     */
    IN(1, Integer.MAX_VALUE),
    /**
     * Strictly greater than the value.
     */
    GREATER_THAN(1, 1),
    /**
     * Strictly less than the value.
     */
    LESS_THAN(1, 1),
    /**
     * Between the two values, bounds included.
     */
    BETWEEN(2, 2);

    private final int minValues;
    private final int maxValues;

    FilterOperator(int minValues, int maxValues) {
        this.minValues = minValues;
        this.maxValues = maxValues;
    }

    boolean accepts(int valueCount) {
        return valueCount >= minValues && valueCount <= maxValues;
    }
}
