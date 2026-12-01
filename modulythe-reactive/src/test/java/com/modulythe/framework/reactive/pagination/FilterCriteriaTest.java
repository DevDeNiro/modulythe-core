package com.modulythe.framework.reactive.pagination;

import com.modulythe.framework.domain.common.pagination.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.data.relational.core.query.Criteria;

import java.time.LocalDate;
import java.util.List;

import static com.modulythe.framework.domain.common.pagination.FilterOperator.BETWEEN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.CONTAINS;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.EQUALS;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.GREATER_THAN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.IN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.LESS_THAN;
import static org.assertj.core.api.Assertions.assertThat;

class FilterCriteriaTest {

    private static final LocalDate JANUARY = LocalDate.of(2026, 1, 1);
    private static final LocalDate FEBRUARY = LocalDate.of(2026, 2, 1);

    private static String render(Filter... filters) {
        return FilterCriteria.of(List.of(filters)).toString();
    }

    @Test
    void noFilterGivesEmptyCriteria() {
        assertThat(FilterCriteria.of(List.of()).isEmpty()).isTrue();
    }

    @Test
    void translatesEachOperator() {
        assertThat(render(Filter.of("status", EQUALS, "OPEN"))).contains("status = 'OPEN'");
        assertThat(render(Filter.of("status", IN, "OPEN", "CLOSED"))).contains("status IN ('OPEN', 'CLOSED')");
        assertThat(render(Filter.of("day", GREATER_THAN, JANUARY))).contains("day > '2026-01-01'");
        assertThat(render(Filter.of("day", LESS_THAN, FEBRUARY))).contains("day < '2026-02-01'");
        assertThat(render(Filter.of("day", BETWEEN, JANUARY, FEBRUARY)))
                .contains("day BETWEEN 2026-01-01 AND 2026-02-01");
    }

    @Test
    void containsIsACaseInsensitiveLikeWithEscapedWildcards() {
        Criteria criteria = FilterCriteria.of(List.of(Filter.of("name", CONTAINS, "100%")));

        assertThat(criteria.toString()).contains("name LIKE '%100\\%%'");
        assertThat(criteria.getGroup()).singleElement().satisfies(group -> assertThat(group.isIgnoreCase()).isTrue());
    }

    @Test
    void combinesFiltersWithAndAndPropertiesWithAGroupedOr() {
        String rendered = render(
                Filter.of("status", EQUALS, "OPEN"),
                new Filter(List.of("title", "description"), CONTAINS, List.of("doe")));

        assertThat(rendered)
                .isEqualTo("(status = 'OPEN') AND (title LIKE '%doe%' OR (description LIKE '%doe%'))");
    }
}
