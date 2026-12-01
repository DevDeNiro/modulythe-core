package com.modulythe.framework.application.pagination;

import com.modulythe.framework.domain.common.pagination.Filter;
import com.modulythe.framework.domain.common.pagination.FilterBoolean;
import com.modulythe.framework.domain.common.pagination.FilterDate;
import com.modulythe.framework.domain.common.pagination.FilterList;
import com.modulythe.framework.domain.common.pagination.FilterListValues;
import com.modulythe.framework.domain.common.pagination.FilterNumber;
import com.modulythe.framework.domain.common.pagination.FilterRange;
import com.modulythe.framework.domain.common.pagination.FilterString;
import com.modulythe.framework.domain.common.pagination.PageableModel;
import com.modulythe.framework.domain.common.pagination.SortModel;
import com.modulythe.framework.domain.exception.BusinessError;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static com.modulythe.framework.domain.common.pagination.Filter.FilterType.BOOLEAN;
import static com.modulythe.framework.domain.common.pagination.Filter.FilterType.LIST;
import static com.modulythe.framework.domain.common.pagination.Filter.FilterType.NUMBER;
import static com.modulythe.framework.domain.common.pagination.Filter.FilterType.STRING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaginationFactoryTest {

    private static final LocalDate JANUARY = LocalDate.of(2026, 1, 1);
    private static final LocalDate FEBRUARY = LocalDate.of(2026, 2, 1);

    @ParameterizedTest
    @CsvSource({"1, 0", "3, 2", "0, 0", "-5, 0"})
    void convertsTheOneBasedPageNumber(int page, int expectedPageNumber) {
        assertThat(PaginationFactory.createPageable(page, 20, SortModel.empty()).pageNumber())
                .isEqualTo(expectedPageNumber);
    }

    @Test
    void createsASingleColumnSort() {
        PageableModel pageable = PaginationFactory.createPageable(2, 10, "sentAt", SortModel.Direction.DESC);

        assertThat(pageable.itemsPerPage()).isEqualTo(10);
        assertThat(pageable.sort()).isEqualTo(SortModel.by("sentAt", SortModel.Direction.DESC));
    }

    @Test
    void createsAStringFilterUnlessTheValueIsIgnored() {
        assertThat(PaginationFactory.createFilters("type", "MEETING", "ALL"))
                .singleElement()
                .isInstanceOfSatisfying(FilterString.class, filter -> assertThat(filter.getValue()).isEqualTo("MEETING"));
        assertThat(PaginationFactory.createFilters("type", "ALL", "ALL")).isEmpty();
        assertThat(PaginationFactory.createFilters("type", " ", "ALL")).isEmpty();
        assertThat(PaginationFactory.createFilters("type", (String) null, "ALL")).isEmpty();
    }

    @Test
    void createsTypedFilters() {
        FilterListValues values = new FilterListValues(List.of("B"));

        assertThat(PaginationFactory.createFilter("name", "john", STRING)).isInstanceOf(FilterString.class);
        assertThat(((FilterBoolean) PaginationFactory.createFilter("active", "TRUE", BOOLEAN)).getValue()).isTrue();
        assertThat(((FilterBoolean) PaginationFactory.createFilter("active", false, BOOLEAN)).getValue()).isFalse();
        assertThat(((FilterNumber) PaginationFactory.createFilter("age", "42", NUMBER)).getValue()).isEqualTo(42.0);
        assertThat(((FilterNumber) PaginationFactory.createFilter("age", 7, NUMBER)).getValue()).isEqualTo(7.0);
        assertThat(((FilterList) PaginationFactory.createFilter("status", List.of("A", 1), LIST)).getValues().getValues())
                .containsExactly("A", "1");
        assertThat(((FilterList) PaginationFactory.createFilter("status", values, LIST)).getValues()).isSameAs(values);
    }

    @Test
    void returnsNoFilterWithoutKeyOrValue() {
        assertThat(PaginationFactory.createFilter(" ", "john", STRING)).isNull();
        assertThat(PaginationFactory.createFilter("name", null, STRING)).isNull();
        assertThat(PaginationFactory.createFilters("name", (Object) null, STRING)).isEmpty();
        assertThat(PaginationFactory.createFilters("name", (Object) "john", STRING)).hasSize(1);
    }

    static Stream<Arguments> valuesNotMatchingTheType() {
        return Stream.of(
                Arguments.of("active", "yes", BOOLEAN),
                Arguments.of("age", "forty", NUMBER),
                Arguments.of("status", "OPEN", LIST));
    }

    @ParameterizedTest
    @MethodSource("valuesNotMatchingTheType")
    void rejectsValuesNotMatchingTheType(String key, Object value, Filter.FilterType type) {
        assertThatThrownBy(() -> PaginationFactory.createFilter(key, value, type))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCategory()).isEqualTo(ErrorCategory.VALIDATION);
                    assertThat(exception.getBusinessErrors()).extracting(BusinessError::code)
                            .containsExactly("FILTER_VALUE_INVALID");
                });
    }

    @ParameterizedTest
    @EnumSource(value = Filter.FilterType.class, names = {"DATE", "RANGE"})
    void dateAndRangeFiltersHaveDedicatedFactoryMethods(Filter.FilterType type) {
        assertThatIllegalArgumentException().isThrownBy(() -> PaginationFactory.createFilter("key", "value", type));
    }

    @Test
    void createsDateFilters() {
        FilterDate between = (FilterDate) PaginationFactory.createDateFilter("at", JANUARY, FEBRUARY);
        FilterDate after = (FilterDate) PaginationFactory.createDateFilter("at", JANUARY, FilterDate.FilterDateType.AFTER);
        FilterDate before = (FilterDate) PaginationFactory.createDateFilter("at", FEBRUARY, FilterDate.FilterDateType.BEFORE);

        assertThat(between.getFilterDateType()).isEqualTo(FilterDate.FilterDateType.BETWEEN);
        assertThat(between.getStartDate()).isEqualTo(JANUARY);
        assertThat(between.getEndDate()).isEqualTo(FEBRUARY);
        assertThat(after.getStartDate()).isEqualTo(JANUARY);
        assertThat(before.getEndDate()).isEqualTo(FEBRUARY);
    }

    @Test
    void dateFilterNeedsAllItsArguments() {
        assertThat(PaginationFactory.createDateFilter("at", null, FEBRUARY)).isNull();
        assertThat(PaginationFactory.createDateFilter("at", JANUARY, (FilterDate.FilterDateType) null)).isNull();
        assertThatIllegalArgumentException().isThrownBy(
                () -> PaginationFactory.createDateFilter("at", JANUARY, FilterDate.FilterDateType.BETWEEN));
    }

    @Test
    void createsRangeAndListFilters() {
        FilterRange range = (FilterRange) PaginationFactory.createRangeFilter("age", 18, 30);

        assertThat(range.getMin()).isEqualTo(18);
        assertThat(range.getMax()).isEqualTo(30);
        assertThat(PaginationFactory.createRangeFilter(" ", 1, 2)).isNull();
        assertThat(PaginationFactory.createListFilter("status", List.of("OPEN"))).isInstanceOf(FilterList.class);
        assertThat(PaginationFactory.createListFilter("status", List.of())).isNull();
    }
}
