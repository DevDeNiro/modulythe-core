package com.modulythe.framework.domain.common.pagination;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static com.modulythe.framework.domain.BusinessErrorAssertions.assertBusinessError;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.BETWEEN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.CONTAINS;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.EQUALS;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.GREATER_THAN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.IN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.LESS_THAN;
import static com.modulythe.framework.domain.exception.ErrorCategory.VALIDATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class FilterTest {

    private static final LocalDate JANUARY = LocalDate.of(2026, 1, 1);
    private static final LocalDate FEBRUARY = LocalDate.of(2026, 2, 1);

    static Stream<Arguments> validFilters() {
        return Stream.of(
                Arguments.of(EQUALS, List.of(42L)),
                Arguments.of(CONTAINS, List.of("doe")),
                Arguments.of(IN, List.of("OPEN", "CLOSED", "ARCHIVED")),
                Arguments.of(GREATER_THAN, List.of(JANUARY)),
                Arguments.of(LESS_THAN, List.of(FEBRUARY)),
                Arguments.of(BETWEEN, List.of(JANUARY, FEBRUARY)),
                Arguments.of(BETWEEN, List.of(JANUARY, JANUARY)));
    }

    @ParameterizedTest
    @MethodSource("validFilters")
    void acceptsTheValuesExpectedByTheOperator(FilterOperator operator, List<Object> values) {
        Filter filter = new Filter(List.of("field"), operator, values);

        assertThat(filter.values()).isEqualTo(values);
        assertThat(filter.value()).isEqualTo(values.getFirst());
    }

    static Stream<Arguments> invalidFilters() {
        return Stream.of(
                Arguments.of(EQUALS, List.of()),
                Arguments.of(EQUALS, List.of(1L, 2L)),
                Arguments.of(IN, List.of()),
                Arguments.of(BETWEEN, List.of(JANUARY)),
                Arguments.of(BETWEEN, List.of(FEBRUARY, JANUARY)),
                Arguments.of(CONTAINS, List.of(42L)));
    }

    @ParameterizedTest
    @MethodSource("invalidFilters")
    void rejectsValuesNotExpectedByTheOperator(FilterOperator operator, List<Object> values) {
        assertBusinessError(() -> new Filter(List.of("field"), operator, values), VALIDATION, "FILTER_INVALID");
    }

    @Test
    void requiresAtLeastOneNonBlankProperty() {
        assertBusinessError(() -> new Filter(List.of(), EQUALS, List.of(1L)), VALIDATION, "FILTER_INVALID");
        assertBusinessError(() -> new Filter(List.of("title", " "), CONTAINS, List.of("x")), VALIDATION, "FILTER_INVALID");
        assertThatNullPointerException().isThrownBy(() -> new Filter(List.of("field"), null, List.of(1L)));
    }

    @Test
    void ofFiltersASingleProperty() {
        Filter filter = Filter.of("status", IN, "OPEN", "CLOSED");

        assertThat(filter.properties()).containsExactly("status");
        assertThat(filter.operator()).isEqualTo(IN);
        assertThat(filter.values()).containsExactly("OPEN", "CLOSED");
    }

    @Test
    void propertiesAndValuesAreImmutableCopies() {
        List<String> properties = new ArrayList<>(List.of("title", "description"));
        List<Object> values = new ArrayList<>(List.of("doe"));

        Filter filter = new Filter(properties, CONTAINS, values);
        properties.clear();
        values.clear();

        assertThat(filter.properties()).containsExactly("title", "description");
        assertThat(filter.values()).containsExactly("doe");
    }
}
