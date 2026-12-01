package com.modulythe.framework.application.pagination;

import com.modulythe.framework.domain.common.pagination.*;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Builds pagination and filtering models from request parameters.
 * <p>
 * Page numbers are 1-based on the request side and 0-based in {@link PageableModel}.
 */
public final class PaginationFactory {

    private PaginationFactory() {
    }

    /**
     * @param page 1-based page number; values below 1 select the first page
     */
    public static PageableModel createPageable(int page, int size, SortModel sort) {
        return new PageableModel(Math.max(page, 1) - 1, size, sort);
    }

    /**
     * @param page 1-based page number; values below 1 select the first page
     */
    public static PageableModel createPageable(int page, int size, String sortColumn, SortModel.Direction sortDirection) {
        return createPageable(page, size, SortModel.by(sortColumn, sortDirection));
    }

    /**
     * Returns a single string filter, or no filter when the key or the value is blank or when the value equals
     * {@code ignoredValue} (e.g. {@code "ALL"}).
     */
    public static List<Filter> createFilters(String filterKey, String filterValue, String ignoredValue) {
        if (StringUtils.isAnyBlank(filterKey, filterValue) || filterValue.equals(ignoredValue)) {
            return List.of();
        }
        return List.of(new FilterString(filterKey, filterValue));
    }

    /**
     * Returns a single filter of the given type, or no filter when the key or the value is absent.
     *
     * @see #createFilter(String, Object, Filter.FilterType)
     */
    public static List<Filter> createFilters(String filterKey, Object filterValue, Filter.FilterType type) {
        Filter filter = createFilter(filterKey, filterValue, type);
        return Objects.isNull(filter) ? List.of() : List.of(filter);
    }

    /**
     * Creates a STRING, BOOLEAN, NUMBER or LIST filter, or returns {@code null} when the key or the value is absent.
     *
     * @throws BusinessException        of category {@link ErrorCategory#VALIDATION} if the value does not match the type
     * @throws IllegalArgumentException for DATE and RANGE, which have dedicated factory methods
     */
    public static @Nullable Filter createFilter(String filterKey, Object filterValue, Filter.FilterType type) {
        if (StringUtils.isBlank(filterKey) || Objects.isNull(filterValue)) {
            return null;
        }
        return switch (type) {
            case STRING -> new FilterString(filterKey, String.valueOf(filterValue));
            case BOOLEAN -> new FilterBoolean(filterKey, toBoolean(filterKey, filterValue));
            case NUMBER -> new FilterNumber(filterKey, toDouble(filterKey, filterValue));
            case LIST -> new FilterList(filterKey, toListValues(filterKey, filterValue));
            case DATE, RANGE -> throw new IllegalArgumentException(
                    "Use createDateFilter or createRangeFilter for " + type + " filters");
        };
    }

    /**
     * Creates a BETWEEN date filter (bounds included), or returns {@code null} when an argument is missing.
     */
    public static @Nullable Filter createDateFilter(String filterKey, LocalDate start, LocalDate end) {
        if (StringUtils.isBlank(filterKey) || Objects.isNull(start) || Objects.isNull(end)) {
            return null;
        }
        return FilterDate.builder()
                .name(filterKey)
                .startDate(start)
                .endDate(end)
                .filterDateType(FilterDate.FilterDateType.BETWEEN)
                .build();
    }

    /**
     * Creates an AFTER or BEFORE date filter, or returns {@code null} when an argument is missing.
     *
     * @throws IllegalArgumentException for BETWEEN, which needs two dates
     */
    public static @Nullable Filter createDateFilter(String filterKey, LocalDate date, FilterDate.FilterDateType type) {
        if (StringUtils.isBlank(filterKey) || Objects.isNull(date) || Objects.isNull(type)) {
            return null;
        }
        FilterDate.FilterDateBuilder builder = FilterDate.builder().name(filterKey).filterDateType(type);
        return switch (type) {
            case AFTER -> builder.startDate(date).build();
            case BEFORE -> builder.endDate(date).build();
            case BETWEEN -> throw new IllegalArgumentException(
                    "For BETWEEN, use createDateFilter(key, start, end)");
        };
    }

    /**
     * Creates an integer range filter (bounds included), or returns {@code null} when the key is blank.
     */
    public static @Nullable Filter createRangeFilter(String filterKey, int min, int max) {
        if (StringUtils.isBlank(filterKey)) {
            return null;
        }
        return FilterRange.builder().name(filterKey).min(min).max(max).build();
    }

    /**
     * Creates a list filter, or returns {@code null} when the key is blank or there is no value.
     */
    public static @Nullable Filter createListFilter(String filterKey, List<String> values) {
        if (StringUtils.isBlank(filterKey) || Objects.isNull(values) || values.isEmpty()) {
            return null;
        }
        return new FilterList(filterKey, new FilterListValues(values));
    }

    private static Boolean toBoolean(String filterKey, Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        String text = String.valueOf(value);
        if ("true".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text)) {
            return Boolean.valueOf(text);
        }
        throw invalidValue(filterKey, "a boolean");
    }

    private static Double toDouble(String filterKey, Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw invalidValue(filterKey, "a number");
        }
    }

    private static FilterListValues toListValues(String filterKey, Object value) {
        if (value instanceof FilterListValues values) {
            return values;
        }
        if (value instanceof List<?> list) {
            return new FilterListValues(list.stream().map(String::valueOf).toList());
        }
        throw invalidValue(filterKey, "a list");
    }

    private static BusinessException invalidValue(String filterKey, String expected) {
        return BusinessException.of(ErrorCategory.VALIDATION, "FILTER_VALUE_INVALID",
                "Filter '" + filterKey + "' expects " + expected);
    }
}
