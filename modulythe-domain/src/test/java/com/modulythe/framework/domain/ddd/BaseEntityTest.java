package com.modulythe.framework.domain.ddd;

import com.modulythe.framework.domain.model.UniqueId;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class BaseEntityTest {

    static final class Customer extends BaseEntity<UniqueId> {
        Customer(UniqueId id) {
            super(id);
        }
    }

    static final class Supplier extends BaseEntity<UniqueId> {
        Supplier(UniqueId id) {
            super(id);
        }
    }

    private final UniqueId id = UniqueId.generate();

    @Test
    void entitiesWithTheSameIdAreEqual() {
        assertThat(new Customer(id)).isEqualTo(new Customer(id)).hasSameHashCodeAs(new Customer(id));
    }

    @Test
    void entitiesWithDifferentIdsAreNotEqual() {
        assertThat(new Customer(id)).isNotEqualTo(new Customer(UniqueId.generate()));
    }

    @Test
    void entitiesOfDifferentClassesAreNotEqualEvenWithTheSameId() {
        assertThat(new Customer(id)).isNotEqualTo(new Supplier(id));
    }

    @Test
    @SuppressWarnings({"EqualsWithItself", "ConstantValue"})
    void equalsHandlesTheSameInstanceAndNull() {
        Customer customer = new Customer(id);
        assertThat(customer.equals(customer)).isTrue();
        assertThat(customer.equals(null)).isFalse();
    }

    @Test
    void idIsRequired() {
        assertThatNullPointerException().isThrownBy(() -> new Customer(null));
    }

    @Test
    void toStringShowsTheClassAndTheId() {
        assertThat(new Customer(id)).hasToString("Customer[id=" + id + "]");
    }
}
