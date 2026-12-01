package com.modulythe.framework.domain.common.pagination;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Filter on a string value; the infrastructure decides between exact and partial match.
 */
public final class FilterString extends Filter {

    private final String value;

    private FilterString(FilterStringBuilder builder) {
        super(builder, FilterType.STRING);
        this.value = Objects.requireNonNull(builder.value, "Filter string value cannot be null");
    }

    public FilterString(String name, String value) {
        this(builder().name(name).value(value));
    }

    public static FilterStringBuilder builder() {
        return new FilterStringBuilder();
    }

    public String getValue() {
        return value;
    }

    public static final class FilterStringBuilder extends FilterBuilder<FilterString, FilterStringBuilder> {

        private @Nullable String value;

        public FilterStringBuilder value(String value) {
            this.value = value;
            return this;
        }

        @Override
        protected FilterStringBuilder self() {
            return this;
        }

        @Override
        public FilterString build() {
            return new FilterString(this);
        }
    }
}
