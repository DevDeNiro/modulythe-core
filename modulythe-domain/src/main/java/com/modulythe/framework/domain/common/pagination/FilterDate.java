package com.modulythe.framework.domain.common.pagination;

import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;

/**
 * Filter on a date: between two dates (inclusive), after a start date or before an end date.
 */
public final class FilterDate extends Filter {

    public enum FilterDateType {
        BETWEEN,
        AFTER,
        BEFORE
    }

    private final @Nullable LocalDate startDate;
    private final @Nullable LocalDate endDate;
    private final FilterDateType filterDateType;

    /**
     * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if a date required by the type is
     *                           missing, or if the start date is after the end date
     */
    private FilterDate(FilterDateBuilder builder) {
        super(builder, FilterType.DATE);
        this.startDate = builder.startDate;
        this.endDate = builder.endDate;
        this.filterDateType = Objects.requireNonNull(builder.filterDateType, "Filter date type cannot be null");
        switch (filterDateType) {
            case BETWEEN -> {
                if (Objects.isNull(startDate) || Objects.isNull(endDate)) {
                    throw invalid("Start date and end date must be provided for BETWEEN filter date type");
                }
                if (startDate.isAfter(endDate)) {
                    throw invalid("Start date must be before or equal to end date");
                }
            }
            case AFTER -> {
                if (Objects.isNull(startDate)) {
                    throw invalid("Start date must be provided for AFTER filter date type");
                }
            }
            case BEFORE -> {
                if (Objects.isNull(endDate)) {
                    throw invalid("End date must be provided for BEFORE filter date type");
                }
            }
        }
    }

    public static FilterDateBuilder builder() {
        return new FilterDateBuilder();
    }

    public @Nullable LocalDate getStartDate() {
        return startDate;
    }

    public @Nullable LocalDate getEndDate() {
        return endDate;
    }

    public FilterDateType getFilterDateType() {
        return filterDateType;
    }

    public static FilterDateType parseType(String name) {
        return Arrays.stream(FilterDateType.values())
                .filter(filterDateType -> filterDateType.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown filter date type: " + name));
    }

    private static BusinessException invalid(String message) {
        return BusinessException.of(ErrorCategory.VALIDATION, "FILTER_DATE_INVALID", message);
    }

    public static final class FilterDateBuilder extends FilterBuilder<FilterDate, FilterDateBuilder> {

        private @Nullable LocalDate startDate;
        private @Nullable LocalDate endDate;
        private @Nullable FilterDateType filterDateType;

        public FilterDateBuilder startDate(LocalDate startDate) {
            this.startDate = startDate;
            return this;
        }

        public FilterDateBuilder endDate(LocalDate endDate) {
            this.endDate = endDate;
            return this;
        }

        public FilterDateBuilder filterDateType(FilterDateType filterDateType) {
            this.filterDateType = filterDateType;
            return this;
        }

        @Override
        protected FilterDateBuilder self() {
            return this;
        }

        @Override
        public FilterDate build() {
            return new FilterDate(this);
        }
    }
}
