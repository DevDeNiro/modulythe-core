package com.modulythe.framework.application.query;

import com.modulythe.framework.domain.common.pagination.Filter;
import com.modulythe.framework.domain.common.pagination.FilterOperator;
import com.modulythe.framework.domain.common.pagination.PageableModel;
import com.modulythe.framework.domain.common.pagination.SortModel;
import com.modulythe.framework.domain.exception.BusinessError;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static com.modulythe.framework.domain.common.pagination.FilterOperator.BETWEEN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.CONTAINS;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.EQUALS;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.IN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuerySchemaTest {

    enum Status {OPEN, CLOSED}

    private final QuerySchema schema = QuerySchema.builder()
            .filter("status", FieldType.enumOf(Status.class), EQUALS, IN)
            .filter("type", "eventType", FieldType.STRING, EQUALS)
            .filter("active", FieldType.BOOLEAN, EQUALS)
            .filter("count", FieldType.LONG, EQUALS)
            .filter("amount", FieldType.DECIMAL, EQUALS)
            .filter("day", FieldType.DATE, BETWEEN)
            .filter("at", FieldType.DATE_TIME, EQUALS)
            .filter("instant", FieldType.INSTANT, EQUALS)
            .filter("owner", FieldType.UUID, EQUALS)
            .search("q", "title", "description")
            .sortable("createdAt")
            .maxPageSize(50)
            .build();

    @Test
    void convertsTheValuesToTheFieldType() {
        UUID owner = UUID.randomUUID();

        assertThat(schema.filter("status", IN, "open", " CLOSED ").values()).containsExactly(Status.OPEN, Status.CLOSED);
        assertThat(schema.filter("active", EQUALS, "TRUE").value()).isEqualTo(true);
        assertThat(schema.filter("count", EQUALS, "42").value()).isEqualTo(42L);
        assertThat(schema.filter("amount", EQUALS, "9.90").value()).isEqualTo(new BigDecimal("9.90"));
        assertThat(schema.filter("day", BETWEEN, "2026-01-01", "2026-01-31").values())
                .containsExactly(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        assertThat(schema.filter("at", EQUALS, "2026-01-01T10:00:00").value()).isEqualTo(LocalDateTime.of(2026, 1, 1, 10, 0));
        assertThat(schema.filter("instant", EQUALS, "2026-01-01T10:00:00Z").value())
                .isEqualTo(Instant.parse("2026-01-01T10:00:00Z"));
        assertThat(schema.filter("owner", EQUALS, owner.toString()).value()).isEqualTo(owner);
    }

    @Test
    void mapsTheRequestNameToTheProperty() {
        Filter filter = schema.filter("type", EQUALS, "MEETING");

        assertThat(filter.properties()).containsExactly("eventType");
        assertThat(filter.value()).isEqualTo("MEETING");
    }

    @Test
    void searchMatchesAnyOfItsProperties() {
        Filter filter = schema.filter("q", CONTAINS, "doe");

        assertThat(filter.properties()).containsExactly("title", "description");
        assertThat(filter.operator()).isEqualTo(CONTAINS);
    }

    @ParameterizedTest
    @CsvSource({"password, EQUALS", "status, CONTAINS", "q, EQUALS"})
    void rejectsFieldsAndOperatorsThatAreNotAllowed(String field, FilterOperator operator) {
        assertValidationError(() -> schema.filter(field, operator, "x"), "FILTER_NOT_ALLOWED");
    }

    @ParameterizedTest
    @CsvSource({"status, EQUALS, UNKNOWN", "active, EQUALS, yes", "count, EQUALS, forty-two",
            "day, BETWEEN, 31/12/2026", "owner, EQUALS, 42"})
    void rejectsValuesThatDoNotMatchTheFieldType(String field, FilterOperator operator, String value) {
        assertValidationError(() -> schema.filter(field, operator, value), "FILTER_VALUE_INVALID");
    }

    @Test
    void buildsAOneBasedPageRequest() {
        PageableModel pageable = schema.pageable(3, 20, "createdAt", SortModel.Direction.DESC);

        assertThat(pageable.pageNumber()).isEqualTo(2);
        assertThat(pageable.itemsPerPage()).isEqualTo(20);
        assertThat(pageable.sort()).isEqualTo(SortModel.by("createdAt", SortModel.Direction.DESC));
        assertThat(schema.pageable(0, 20).pageNumber()).isZero();
        assertThat(schema.pageable(1, 20).sort().isEmpty()).isTrue();
    }

    @Test
    void rejectsTooLargePagesAndUnknownSorts() {
        assertValidationError(() -> schema.pageable(1, 51), "PAGE_SIZE_TOO_LARGE");
        assertValidationError(() -> schema.pageable(1, 20, "password", SortModel.Direction.ASC), "SORT_NOT_ALLOWED");
        assertThat(QuerySchema.builder().build().pageable(1, QuerySchema.DEFAULT_MAX_PAGE_SIZE).itemsPerPage())
                .isEqualTo(QuerySchema.DEFAULT_MAX_PAGE_SIZE);
    }

    @Test
    void rejectsAnInvalidSchema() {
        QuerySchema.Builder builder = QuerySchema.builder();

        assertThatIllegalArgumentException().isThrownBy(() -> builder.filter("status", FieldType.STRING));
        assertThatIllegalArgumentException().isThrownBy(() -> builder.maxPageSize(0));
    }

    private static void assertValidationError(ThrowingCallable call, String code) {
        assertThatThrownBy(call).isInstanceOfSatisfying(BusinessException.class, exception -> {
            assertThat(exception.getCategory()).isEqualTo(ErrorCategory.VALIDATION);
            assertThat(exception.getBusinessErrors()).extracting(BusinessError::code).containsExactly(code);
        });
    }
}
