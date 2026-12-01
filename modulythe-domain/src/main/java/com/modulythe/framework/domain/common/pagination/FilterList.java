package com.modulythe.framework.domain.common.pagination;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Filter matching one of several allowed values.
 */
public final class FilterList extends Filter {

    private final FilterListValues values;

    private FilterList(FilterListBuilder builder) {
        super(builder, FilterType.LIST);
        this.values = Objects.requireNonNull(builder.values, "Filter list values cannot be null");
    }

    public FilterList(String name, FilterListValues values) {
        this(builder().name(name).values(values));
    }

    public static FilterListBuilder builder() {
        return new FilterListBuilder();
    }

    public FilterListValues getValues() {
        return values;
    }

    public static final class FilterListBuilder extends FilterBuilder<FilterList, FilterListBuilder> {

        private @Nullable FilterListValues values;

        public FilterListBuilder values(FilterListValues values) {
            this.values = values;
            return this;
        }

        @Override
        protected FilterListBuilder self() {
            return this;
        }

        @Override
        public FilterList build() {
            return new FilterList(this);
        }
    }
}
