package com.modulythe.framework.domain.common.pagination;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static com.modulythe.framework.domain.BusinessErrorAssertions.assertBusinessError;
import static com.modulythe.framework.domain.common.pagination.FilterDate.FilterDateType.AFTER;
import static com.modulythe.framework.domain.common.pagination.FilterDate.FilterDateType.BEFORE;
import static com.modulythe.framework.domain.common.pagination.FilterDate.FilterDateType.BETWEEN;
import static com.modulythe.framework.domain.exception.ErrorCategory.VALIDATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class FilterTest {

    private static final LocalDate JANUARY = LocalDate.of(2026, 1, 1);
    private static final LocalDate FEBRUARY = LocalDate.of(2026, 2, 1);

    @Test
    void stringFilter() {
        FilterString filter = new FilterString("name", "john");

        assertThat(filter.getName()).isEqualTo("name");
        assertThat(filter.getType()).isEqualTo(Filter.FilterType.STRING);
        assertThat(filter.getValue()).isEqualTo("john");
        assertThat(filter).hasToString("FilterString[name=name]");
    }

    @Test
    void booleanFilter() {
        FilterBoolean filter = FilterBoolean.builder().name("active").value(true).build();

        assertThat(filter.getType()).isEqualTo(Filter.FilterType.BOOLEAN);
        assertThat(filter.getValue()).isTrue();
        assertThat(new FilterBoolean("active", false).getValue()).isFalse();
    }

    @Test
    void numberFilter() {
        FilterNumber filter = FilterNumber.builder().name("age").value(42.0).build();

        assertThat(filter.getType()).isEqualTo(Filter.FilterType.NUMBER);
        assertThat(filter.getValue()).isEqualTo(42.0);
        assertThat(new FilterNumber("age", 7.0).getValue()).isEqualTo(7.0);
    }

    @Test
    void listFilter() {
        FilterListValues values = new FilterListValues(List.of("OPEN", "CLOSED"));

        FilterList filter = FilterList.builder().name("status").values(values).build();

        assertThat(filter.getType()).isEqualTo(Filter.FilterType.LIST);
        assertThat(filter.getValues()).isEqualTo(new FilterListValues(List.of("OPEN", "CLOSED")));
        assertThat(new FilterList("status", values).getValues().getValues()).containsExactly("OPEN", "CLOSED");
    }

    @Test
    void rangeFilter() {
        FilterRange filter = FilterRange.builder().name("age").min(18).max(30).build();

        assertThat(filter.getType()).isEqualTo(Filter.FilterType.RANGE);
        assertThat(filter.getMin()).isEqualTo(18);
        assertThat(filter.getMax()).isEqualTo(30);
    }

    @Test
    void rangeFilterRejectsAMinimumAboveTheMaximum() {
        assertBusinessError(() -> FilterRange.builder().name("age").min(30).max(18).build(), VALIDATION,
                "FILTER_RANGE_INVALID");
    }

    @Test
    void dateFilters() {
        FilterDate between = FilterDate.builder().name("at").filterDateType(BETWEEN)
                .startDate(JANUARY).endDate(FEBRUARY).build();
        FilterDate after = FilterDate.builder().name("at").filterDateType(AFTER).startDate(JANUARY).build();
        FilterDate before = FilterDate.builder().name("at").filterDateType(BEFORE).endDate(FEBRUARY).build();

        assertThat(between.getType()).isEqualTo(Filter.FilterType.DATE);
        assertThat(between.getFilterDateType()).isEqualTo(BETWEEN);
        assertThat(between.getStartDate()).isEqualTo(JANUARY);
        assertThat(between.getEndDate()).isEqualTo(FEBRUARY);
        assertThat(after.getStartDate()).isEqualTo(JANUARY);
        assertThat(before.getEndDate()).isEqualTo(FEBRUARY);
    }

    static Stream<FilterDate.FilterDateBuilder> inconsistentDateFilters() {
        return Stream.of(
                FilterDate.builder().name("at").filterDateType(BETWEEN).startDate(JANUARY),
                FilterDate.builder().name("at").filterDateType(BETWEEN).endDate(FEBRUARY),
                FilterDate.builder().name("at").filterDateType(BETWEEN).startDate(FEBRUARY).endDate(JANUARY),
                FilterDate.builder().name("at").filterDateType(AFTER).endDate(FEBRUARY),
                FilterDate.builder().name("at").filterDateType(BEFORE).startDate(JANUARY));
    }

    @ParameterizedTest
    @MethodSource("inconsistentDateFilters")
    void dateFilterRejectsInconsistentDates(FilterDate.FilterDateBuilder builder) {
        assertBusinessError(builder::build, VALIDATION, "FILTER_DATE_INVALID");
    }

    @Test
    void dateFilterRequiresAType() {
        assertThatNullPointerException().isThrownBy(() -> FilterDate.builder().name("at").startDate(JANUARY).build());
    }

    @Test
    void filterRequiresANameAndAValue() {
        assertThatNullPointerException().isThrownBy(() -> FilterString.builder().value("john").build());
        assertThatNullPointerException().isThrownBy(() -> FilterString.builder().name("name").build());
    }

    @Test
    void typesAreParsedIgnoringCase() {
        assertThat(Filter.fromName("string")).isEqualTo(Filter.FilterType.STRING);
        assertThat(FilterDate.parseType("after")).isEqualTo(AFTER);
        assertThatIllegalArgumentException().isThrownBy(() -> Filter.fromName("unknown"));
        assertThatIllegalArgumentException().isThrownBy(() -> FilterDate.parseType("unknown"));
    }
}
