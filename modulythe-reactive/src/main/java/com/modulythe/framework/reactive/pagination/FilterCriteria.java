package com.modulythe.framework.reactive.pagination;

import com.modulythe.framework.domain.common.pagination.Filter;
import com.modulythe.framework.infrastructure.common.security.SqlSanitizer;
import org.springframework.data.relational.core.query.Criteria;

import java.util.Collection;

/**
 * Translates {@link Filter}s into Spring Data Relational {@link Criteria}, for R2DBC repositories and
 * {@code R2dbcEntityTemplate}. Build the filters with a {@code QuerySchema}: only the properties it allows then reach
 * the database.
 */
public final class FilterCriteria {

    private FilterCriteria() {
    }

    /**
     * Combines the filters with AND. A filter on several properties matches any of them (OR, grouped).
     */
    public static Criteria of(Collection<Filter> filters) {
        Criteria criteria = Criteria.empty();
        for (Filter filter : filters) {
            criteria = criteria.and(anyProperty(filter));
        }
        return criteria;
    }

    private static Criteria anyProperty(Filter filter) {
        Criteria criteria = Criteria.empty();
        for (String property : filter.properties()) {
            Criteria criterion = criterion(property, filter);
            criteria = criteria.isEmpty() ? criterion : criteria.or(criterion);
        }
        return criteria;
    }

    private static Criteria criterion(String property, Filter filter) {
        Criteria.CriteriaStep where = Criteria.where(property);
        return switch (filter.operator()) {
            case EQUALS -> where.is(filter.value());
            case CONTAINS -> where.like(SqlSanitizer.wrapWithWildcards((String) filter.value())).ignoreCase(true);
            case IN -> where.in(filter.values());
            case GREATER_THAN -> where.greaterThan(filter.value());
            case LESS_THAN -> where.lessThan(filter.value());
            case BETWEEN -> where.between(filter.values().get(0), filter.values().get(1));
        };
    }
}
