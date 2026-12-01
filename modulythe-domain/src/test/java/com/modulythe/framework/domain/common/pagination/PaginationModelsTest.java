package com.modulythe.framework.domain.common.pagination;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static com.modulythe.framework.domain.BusinessErrorAssertions.assertBusinessError;
import static com.modulythe.framework.domain.common.pagination.SortModel.Direction.ASC;
import static com.modulythe.framework.domain.exception.ErrorCategory.VALIDATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaginationModelsTest {

    private static final PageableModel FIRST_PAGE = new PageableModel(0, 10);

    @Test
    void pageExposesItsMetadata() {
        PageModel<String> page = PageModel.of(List.of("a", "b"), new PageableModel(1, 2), 5);

        assertThat(page.items()).containsExactly("a", "b");
        assertThat(page.pageNumber()).isEqualTo(1);
        assertThat(page.itemsPerPage()).isEqualTo(2);
        assertThat(page.totalItems()).isEqualTo(5);
        assertThat(page.getNumberOfPages()).isEqualTo(3);
        assertThat(page.isFirst()).isFalse();
        assertThat(page.isLast()).isFalse();
    }

    @Test
    void singlePageIsBothFirstAndLast() {
        PageModel<String> page = PageModel.of(List.of("a"), FIRST_PAGE, 1);

        assertThat(page.isFirst()).isTrue();
        assertThat(page.isLast()).isTrue();
    }

    @Test
    void emptyResultIsAnEmptyLastPage() {
        PageModel<String> page = PageModel.of(List.of(), FIRST_PAGE, 0);

        assertThat(page.getNumberOfPages()).isZero();
        assertThat(page.isFirst()).isTrue();
        assertThat(page.isLast()).isTrue();
    }

    @Test
    void pageBeyondTheLastOneIsEmptyButValid() {
        PageModel<String> page = PageModel.of(List.of(), new PageableModel(4, 10), 12);

        assertThat(page.items()).isEmpty();
        assertThat(page.isLast()).isTrue();
    }

    @Test
    void mapTransformsTheItemsAndKeepsTheMetadata() {
        PageModel<Integer> lengths = PageModel.of(List.of("a", "bcd"), new PageableModel(1, 2), 4).map(String::length);

        assertThat(lengths.items()).containsExactly(1, 3);
        assertThat(lengths.pageNumber()).isEqualTo(1);
        assertThat(lengths.itemsPerPage()).isEqualTo(2);
        assertThat(lengths.totalItems()).isEqualTo(4);
    }

    @Test
    void pageItemsAreAnImmutableCopy() {
        List<String> items = new ArrayList<>(List.of("a"));

        PageModel<String> page = PageModel.of(items, FIRST_PAGE, 1);
        items.add("b");

        assertThat(page.items()).containsExactly("a");
        assertThatThrownBy(() -> page.items().add("c")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void pageRejectsInvalidBounds() {
        assertBusinessError(() -> new PageModel<>(List.of(), -1, 10, 0), VALIDATION, "PAGE_NUMBER_INVALID");
        assertBusinessError(() -> new PageModel<>(List.of(), 0, 0, 0), VALIDATION, "PAGE_SIZE_INVALID");
        assertThatIllegalArgumentException().isThrownBy(() -> new PageModel<>(List.of(), 0, 10, -1));
    }

    @Test
    void pageRequestIsUnsortedByDefault() {
        assertThat(new PageableModel(2, 20).sort()).isEqualTo(SortModel.empty());
    }

    @Test
    void pageRequestKeepsItsSort() {
        SortModel sort = SortModel.by("name", ASC);

        assertThat(new PageableModel(0, 20, sort).sort()).isEqualTo(sort);
    }

    @Test
    void pageRequestRejectsANegativePageNumber() {
        assertBusinessError(() -> new PageableModel(-1, 20), VALIDATION, "PAGE_NUMBER_INVALID");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void pageRequestRejectsANonPositivePageSize(int size) {
        assertBusinessError(() -> new PageableModel(0, size), VALIDATION, "PAGE_SIZE_INVALID");
    }

    @Test
    void pageRequestRequiresASort() {
        assertThatNullPointerException().isThrownBy(() -> new PageableModel(0, 20, null));
    }

    @Test
    void emptySortHasNoOrder() {
        assertThat(SortModel.empty().isEmpty()).isTrue();
        assertThat(SortModel.empty().orders()).isEmpty();
    }

    @Test
    void sortByCreatesASingleOrder() {
        SortModel sort = SortModel.by("name", ASC);

        assertThat(sort.isEmpty()).isFalse();
        assertThat(sort.orders()).containsExactly(new SortModel.Order("name", ASC));
    }

    @Test
    void sortOrdersAreAnImmutableCopy() {
        List<SortModel.Order> orders = new ArrayList<>(List.of(new SortModel.Order("name", ASC)));

        SortModel sort = new SortModel(orders);
        orders.clear();

        assertThat(sort.orders()).hasSize(1);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void sortRejectsABlankProperty(String property) {
        assertBusinessError(() -> new SortModel.Order(property, ASC), VALIDATION, "SORT_PROPERTY_INVALID");
    }

    @Test
    void sortRequiresADirection() {
        assertThatNullPointerException().isThrownBy(() -> new SortModel.Order("name", null));
    }
}
