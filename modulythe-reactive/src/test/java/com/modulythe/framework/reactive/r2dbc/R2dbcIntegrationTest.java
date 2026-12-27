package com.modulythe.framework.reactive.r2dbc;

import com.modulythe.framework.application.query.FieldType;
import com.modulythe.framework.application.query.QuerySchema;
import com.modulythe.framework.domain.common.pagination.Filter;
import com.modulythe.framework.domain.common.pagination.PageModel;
import com.modulythe.framework.domain.common.pagination.PageableModel;
import com.modulythe.framework.domain.common.pagination.SortModel;
import com.modulythe.framework.infrastructure.persistence.PageableMapper;
import io.r2dbc.spi.ConnectionFactories;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.annotation.Id;
import org.springframework.data.domain.Sort;
import org.springframework.data.r2dbc.convert.MappingR2dbcConverter;
import org.springframework.data.r2dbc.convert.R2dbcCustomConversions;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.r2dbc.dialect.H2Dialect;
import org.springframework.data.r2dbc.mapping.R2dbcMappingContext;
import org.springframework.data.relational.core.query.Query;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Flux;

import java.time.LocalDate;
import java.util.List;

import static com.modulythe.framework.domain.common.pagination.FilterOperator.BETWEEN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.CONTAINS;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.EQUALS;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.GREATER_THAN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.IN;
import static com.modulythe.framework.domain.common.pagination.FilterOperator.LESS_THAN;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs query schema filters and pages against a real database (H2 in memory) through Spring Data R2DBC.
 */
class R2dbcIntegrationTest {

    enum Status {
        OPEN,
        CLOSED
    }

    static class StatusConverter extends AbstractR2dbcConverter<Status, String> {

        StatusConverter() {
            super(status -> status.name().substring(0, 1), Status.values());
        }
    }

    record Ticket(@Id Long id, String title, String description, Status status, LocalDate openedOn) {
    }

    private static final QuerySchema SCHEMA = QuerySchema.builder()
            .filter("status", FieldType.enumOf(Status.class), EQUALS, IN)
            .filter("openedOn", FieldType.DATE, GREATER_THAN, LESS_THAN, BETWEEN)
            .search("q", "title", "description")
            .sortable("openedOn")
            .build();

    private static R2dbcEntityTemplate template;

    @BeforeAll
    static void createTickets() {
        StatusConverter converter = new StatusConverter();
        R2dbcCustomConversions conversions = R2dbcCustomConversions.of(H2Dialect.INSTANCE,
                List.of(converter.getWritingGenericConverter(), converter.getReadingGenericConverter()));
        R2dbcMappingContext mappingContext = new R2dbcMappingContext();
        mappingContext.setSimpleTypeHolder(conversions.getSimpleTypeHolder());
        DatabaseClient client = DatabaseClient.create(
                ConnectionFactories.get("r2dbc:h2:mem:///tickets?options=DB_CLOSE_DELAY=-1"));
        template = new R2dbcEntityTemplate(client, H2Dialect.INSTANCE,
                new MappingR2dbcConverter(mappingContext, conversions));

        client.sql("CREATE TABLE ticket (id BIGINT PRIMARY KEY, title VARCHAR(100), description VARCHAR(255),"
                + " status CHAR(1), opened_on DATE)").then().block();
        Flux.just(
                        new Ticket(1L, "Printer jam", "The printer is 100% broken", Status.OPEN, day(1, 10)),
                        new Ticket(2L, "Login issue", "Cannot sign in", Status.CLOSED, day(1, 20)),
                        new Ticket(3L, "printer toner", "Low toner", Status.OPEN, day(2, 5)),
                        new Ticket(4L, "Network", "Wifi_down in room 2", Status.CLOSED, day(2, 15)))
                .concatMap(template::insert)
                .blockLast();
    }

    private static LocalDate day(int month, int dayOfMonth) {
        return LocalDate.of(2026, month, dayOfMonth);
    }

    private static List<Long> ids(Filter... filters) {
        return template.select(Query.query(FilterCriteria.of(List.of(filters))).sort(Sort.by("id")), Ticket.class)
                .map(Ticket::id)
                .collectList()
                .block();
    }

    @Test
    void storesAndFiltersTheColumnValuesOfTheConverter() {
        String status = template.getDatabaseClient().sql("SELECT status FROM ticket WHERE id = 1")
                .map(row -> row.get("status", String.class))
                .one()
                .block();

        assertThat(status).isEqualTo("O");
        assertThat(ids(SCHEMA.filter("status", EQUALS, "open"))).containsExactly(1L, 3L);
        assertThat(ids(SCHEMA.filter("status", IN, "OPEN", "CLOSED"))).containsExactly(1L, 2L, 3L, 4L);
    }

    @Test
    void comparesValuesStrictlyAndBetweenInclusiveBounds() {
        assertThat(ids(SCHEMA.filter("openedOn", GREATER_THAN, "2026-01-20"))).containsExactly(3L, 4L);
        assertThat(ids(SCHEMA.filter("openedOn", LESS_THAN, "2026-01-20"))).containsExactly(1L);
        assertThat(ids(SCHEMA.filter("openedOn", BETWEEN, "2026-01-20", "2026-02-05"))).containsExactly(2L, 3L);
    }

    @Test
    void searchesAnyPropertyIgnoringCaseWithWildcardsAsText() {
        assertThat(ids(SCHEMA.filter("q", CONTAINS, "PRINTER"))).containsExactly(1L, 3L);
        assertThat(ids(SCHEMA.filter("q", CONTAINS, "toner"))).containsExactly(3L);
        assertThat(ids(SCHEMA.filter("q", CONTAINS, "%"))).containsExactly(1L);
        assertThat(ids(SCHEMA.filter("q", CONTAINS, "_"))).containsExactly(4L);
    }

    @Test
    void combinesFiltersWithAnd() {
        assertThat(ids(SCHEMA.filter("status", EQUALS, "OPEN"), SCHEMA.filter("q", CONTAINS, "printer")))
                .containsExactly(1L, 3L);
        assertThat(ids(SCHEMA.filter("status", EQUALS, "CLOSED"), SCHEMA.filter("q", CONTAINS, "printer")))
                .isEmpty();
    }

    @Test
    void buildsASortedPage() {
        PageableModel pageable = SCHEMA.pageable(1, 2, "openedOn", SortModel.Direction.DESC);
        Query query = Query.query(FilterCriteria.of(List.of()));

        PageModel<Ticket> page = ReactivePageBuilder.buildPage(
                template.select(query.with(PageableMapper.toSpringPageable(pageable)), Ticket.class),
                template.count(query, Ticket.class),
                pageable).block();

        assertThat(page).isNotNull();
        assertThat(page.items()).extracting(Ticket::id).containsExactly(4L, 3L);
        assertThat(page.totalItems()).isEqualTo(4);
        assertThat(page.getNumberOfPages()).isEqualTo(2);
    }
}
