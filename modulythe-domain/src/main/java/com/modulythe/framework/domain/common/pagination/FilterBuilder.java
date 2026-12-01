package com.modulythe.framework.domain.common.pagination;

import org.jspecify.annotations.Nullable;

/**
 * Fluent builder of {@link Filter}s, extended by each filter type.
 *
 * @param <T> the type of the filter being built
 * @param <B> the type of the builder subclass
 */
public abstract class FilterBuilder<T extends Filter, B extends FilterBuilder<T, B>> {

    private @Nullable String name;

    public B name(String name) {
        this.name = name;
        return self();
    }

    protected @Nullable String getName() {
        return name;
    }

    protected abstract B self();

    public abstract T build();
}
