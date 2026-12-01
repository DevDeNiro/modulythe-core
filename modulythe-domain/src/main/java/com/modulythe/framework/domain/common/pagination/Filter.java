package com.modulythe.framework.domain.common.pagination;

import java.util.Arrays;
import java.util.Objects;

/**
 * Base class of the filters applied to a page request.
 */
public abstract class Filter {

    private final String name;
    private final FilterType type;

    protected Filter(FilterBuilder<?, ?> builder, FilterType type) {
        this.name = Objects.requireNonNull(builder.getName(), "Filter name cannot be null");
        this.type = Objects.requireNonNull(type, "Filter type cannot be null");
    }

    public String getName() {
        return name;
    }

    public FilterType getType() {
        return type;
    }

    public enum FilterType {
        STRING,
        NUMBER,
        DATE,
        RANGE,
        BOOLEAN,
        LIST
    }

    public static FilterType fromName(String name) {
        return Arrays.stream(FilterType.values())
                .filter(filterType -> filterType.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown filter type: " + name));
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[name=" + name + "]";
    }
}
