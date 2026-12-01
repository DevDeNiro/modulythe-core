package com.modulythe.framework.domain.common.pagination;

import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;

/**
 * Filter on an integer range, bounds included.
 */
public final class FilterRange extends Filter {

    private final int min;
    private final int max;

    /**
     * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if {@code min} is greater than {@code max}
     */
    private FilterRange(FilterRangeBuilder builder) {
        super(builder, FilterType.RANGE);
        if (builder.min > builder.max) {
            throw BusinessException.of(ErrorCategory.VALIDATION, "FILTER_RANGE_INVALID",
                    "Range minimum must be less than or equal to the maximum");
        }
        this.min = builder.min;
        this.max = builder.max;
    }

    public static FilterRangeBuilder builder() {
        return new FilterRangeBuilder();
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }

    public static final class FilterRangeBuilder extends FilterBuilder<FilterRange, FilterRangeBuilder> {

        private int min;
        private int max;

        public FilterRangeBuilder min(int min) {
            this.min = min;
            return this;
        }

        public FilterRangeBuilder max(int max) {
            this.max = max;
            return this;
        }

        @Override
        protected FilterRangeBuilder self() {
            return this;
        }

        @Override
        public FilterRange build() {
            return new FilterRange(this);
        }
    }
}
