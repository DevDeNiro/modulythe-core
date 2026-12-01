package com.modulythe.framework.domain.common.pagination;

import com.modulythe.framework.domain.ddd.BaseValueObject;

import java.util.List;

/**
 * Immutable list of the values accepted by a {@link FilterList}.
 */
public final class FilterListValues extends BaseValueObject {

    private final List<String> values;

    public FilterListValues(List<String> values) {
        this.values = List.copyOf(values);
    }

    public List<String> getValues() {
        return values;
    }

    @Override
    protected List<List<String>> attributesToIncludeInEqualityCheck() {
        return List.of(values);
    }
}
