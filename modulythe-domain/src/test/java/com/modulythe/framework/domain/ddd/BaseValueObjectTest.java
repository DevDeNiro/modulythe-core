package com.modulythe.framework.domain.ddd;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BaseValueObjectTest {

    static final class Money extends BaseValueObject {
        private final BigDecimal amount;
        private final String currency;

        Money(BigDecimal amount, String currency) {
            this.amount = amount;
            this.currency = currency;
        }

        @Override
        protected List<Object> attributesToIncludeInEqualityCheck() {
            return Arrays.asList(amount, currency);
        }
    }

    static final class Price extends BaseValueObject {
        private final BigDecimal amount;
        private final String currency;

        Price(BigDecimal amount, String currency) {
            this.amount = amount;
            this.currency = currency;
        }

        @Override
        protected List<Object> attributesToIncludeInEqualityCheck() {
            return Arrays.asList(amount, currency);
        }
    }

    @Test
    void valueObjectsWithTheSameAttributesAreEqual() {
        assertThat(new Money(BigDecimal.TEN, "EUR"))
                .isEqualTo(new Money(BigDecimal.TEN, "EUR"))
                .hasSameHashCodeAs(new Money(BigDecimal.TEN, "EUR"));
    }

    @Test
    void valueObjectsWithDifferentAttributesAreNotEqual() {
        assertThat(new Money(BigDecimal.TEN, "EUR")).isNotEqualTo(new Money(BigDecimal.TEN, "USD"));
    }

    @Test
    void valueObjectsOfDifferentClassesAreNotEqual() {
        assertThat(new Money(BigDecimal.TEN, "EUR")).isNotEqualTo(new Price(BigDecimal.TEN, "EUR"));
    }

    @Test
    void nullAttributesAreSupported() {
        assertThat(new Money(BigDecimal.ONE, null)).isEqualTo(new Money(BigDecimal.ONE, null));
    }

    @Test
    @SuppressWarnings({"EqualsWithItself", "ConstantValue"})
    void equalsHandlesTheSameInstanceAndNull() {
        Money money = new Money(BigDecimal.ONE, "EUR");
        assertThat(money.equals(money)).isTrue();
        assertThat(money.equals(null)).isFalse();
    }

    @Test
    void toStringShowsTheClassAndTheAttributes() {
        assertThat(new Money(BigDecimal.TEN, "EUR")).hasToString("Money[10, EUR]");
    }
}
