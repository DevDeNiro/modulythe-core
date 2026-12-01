package com.modulythe.framework.application.query;

import com.modulythe.framework.domain.common.pagination.Filter;
import com.modulythe.framework.domain.common.pagination.FilterOperator;
import com.modulythe.framework.domain.common.pagination.PageableModel;
import com.modulythe.framework.domain.common.pagination.SortModel;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * What a client may query on a resource: the filterable fields with their type and operators, the text searches, the
 * sortable properties and the maximum page size. Everything else is rejected, so that a request cannot filter or sort
 * on a property that is not exposed.
 *
 * <pre>{@code
 * QuerySchema schema = QuerySchema.builder()
 *         .filter("status", FieldType.enumOf(Status.class), FilterOperator.EQUALS, FilterOperator.IN)
 *         .filter("createdAt", FieldType.DATE, FilterOperator.GREATER_THAN, FilterOperator.LESS_THAN)
 *         .search("q", "title", "description")
 *         .sortable("createdAt", "title")
 *         .build();
 * }</pre>
 */
public final class QuerySchema {

    public static final int DEFAULT_MAX_PAGE_SIZE = 100;

    private final Map<String, Field> fields;
    private final Set<String> sortableProperties;
    private final int maxPageSize;

    private QuerySchema(Builder builder) {
        this.fields = Map.copyOf(builder.fields);
        this.sortableProperties = Set.copyOf(builder.sortableProperties);
        this.maxPageSize = builder.maxPageSize;
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * @param page 1-based page number; values below 1 select the first page
     * @see #pageable(int, int, SortModel)
     */
    public PageableModel pageable(int page, int size) {
        return pageable(page, size, SortModel.empty());
    }

    /**
     * @param page 1-based page number; values below 1 select the first page
     * @see #pageable(int, int, SortModel)
     */
    public PageableModel pageable(int page, int size, String sortProperty, SortModel.Direction direction) {
        return pageable(page, size, SortModel.by(sortProperty, direction));
    }

    /**
     * @param page 1-based page number; values below 1 select the first page
     * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if the size exceeds the maximum page size
     *                           or a sort property is not sortable
     */
    public PageableModel pageable(int page, int size, SortModel sort) {
        if (size > maxPageSize) {
            throw invalid("PAGE_SIZE_TOO_LARGE", "Page size must not exceed " + maxPageSize);
        }
        for (SortModel.Order order : sort.orders()) {
            if (!sortableProperties.contains(order.property())) {
                throw invalid("SORT_NOT_ALLOWED", "Sorting by '" + order.property() + "' is not allowed");
            }
        }
        return new PageableModel(Math.max(page, 1) - 1, size, sort);
    }

    /**
     * @see #filter(String, FilterOperator, List)
     */
    public Filter filter(String field, FilterOperator operator, String... rawValues) {
        return filter(field, operator, List.of(rawValues));
    }

    /**
     * Converts a filter of the request into a typed {@link Filter}.
     *
     * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if the field or the operator is not
     *                           allowed, or if a value does not match the field type
     */
    public Filter filter(String field, FilterOperator operator, List<String> rawValues) {
        Field definition = fields.get(field);
        if (Objects.isNull(definition)) {
            throw invalid("FILTER_NOT_ALLOWED", "Filtering on '" + field + "' is not allowed");
        }
        if (!definition.operators().contains(operator)) {
            throw invalid("FILTER_NOT_ALLOWED", "Operator " + operator + " is not allowed on '" + field + "'");
        }
        List<Object> values = rawValues.stream().<Object>map(value -> definition.type().parse(field, value)).toList();
        return new Filter(definition.properties(), operator, values);
    }

    private static BusinessException invalid(String code, String message) {
        return BusinessException.of(ErrorCategory.VALIDATION, code, message);
    }

    private record Field(List<String> properties, FieldType<?> type, Set<FilterOperator> operators) {
    }

    public static final class Builder {

        private final Map<String, Field> fields = new LinkedHashMap<>();
        private final Set<String> sortableProperties = new LinkedHashSet<>();
        private int maxPageSize = DEFAULT_MAX_PAGE_SIZE;

        private Builder() {
        }

        /**
         * Allows filtering a property, under its own name.
         */
        public Builder filter(String property, FieldType<?> type, FilterOperator... operators) {
            return filter(property, property, type, operators);
        }

        /**
         * Allows filtering a property under another name in the request.
         */
        public Builder filter(String field, String property, FieldType<?> type, FilterOperator... operators) {
            if (operators.length == 0) {
                throw new IllegalArgumentException("Field '" + field + "' needs at least one operator");
            }
            fields.put(field, new Field(List.of(property), type, Set.of(operators)));
            return this;
        }

        /**
         * Allows a text search: CONTAINS on several properties, any of them may match.
         */
        public Builder search(String field, String... properties) {
            fields.put(field, new Field(List.of(properties), FieldType.STRING, Set.of(FilterOperator.CONTAINS)));
            return this;
        }

        public Builder sortable(String... properties) {
            sortableProperties.addAll(List.of(properties));
            return this;
        }

        public Builder maxPageSize(int maxPageSize) {
            if (maxPageSize < 1) {
                throw new IllegalArgumentException("Maximum page size must be greater than 0");
            }
            this.maxPageSize = maxPageSize;
            return this;
        }

        public QuerySchema build() {
            return new QuerySchema(this);
        }
    }
}
