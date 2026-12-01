package com.modulythe.framework.domain.common.pagination;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Filter on a boolean value.
 */
public final class FilterBoolean extends Filter {

    private final Boolean value;

    private FilterBoolean(FilterBooleanBuilder builder) {
        super(builder, FilterType.BOOLEAN);
        this.value = Objects.requireNonNull(builder.value, "Filter boolean value cannot be null");
    }

    public FilterBoolean(String name, Boolean value) {
        this(builder().name(name).value(value));
    }

    public static FilterBooleanBuilder builder() {
        return new FilterBooleanBuilder();
    }

    public Boolean getValue() {
        return value;
    }

    public static final class FilterBooleanBuilder extends FilterBuilder<FilterBoolean, FilterBooleanBuilder> {

        private @Nullable Boolean value;

        public FilterBooleanBuilder value(Boolean value) {
            this.value = value;
            return this;
        }

        @Override
        protected FilterBooleanBuilder self() {
            return this;
        }

        @Override
        public FilterBoolean build() {
            return new FilterBoolean(this);
        }
    }
}
