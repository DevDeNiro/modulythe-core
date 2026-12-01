package com.modulythe.framework.domain.common.pagination;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Filter on an exact numeric value.
 */
public final class FilterNumber extends Filter {

    private final Double value;

    private FilterNumber(FilterNumberBuilder builder) {
        super(builder, FilterType.NUMBER);
        this.value = Objects.requireNonNull(builder.value, "Filter number value cannot be null");
    }

    public FilterNumber(String name, Double value) {
        this(builder().name(name).value(value));
    }

    public static FilterNumberBuilder builder() {
        return new FilterNumberBuilder();
    }

    public Double getValue() {
        return value;
    }

    public static final class FilterNumberBuilder extends FilterBuilder<FilterNumber, FilterNumberBuilder> {

        private @Nullable Double value;

        public FilterNumberBuilder value(Double value) {
            this.value = value;
            return this;
        }

        @Override
        protected FilterNumberBuilder self() {
            return this;
        }

        @Override
        public FilterNumber build() {
            return new FilterNumber(this);
        }
    }
}
