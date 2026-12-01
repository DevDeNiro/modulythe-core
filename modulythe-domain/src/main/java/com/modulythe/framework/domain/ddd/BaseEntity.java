package com.modulythe.framework.domain.ddd;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Base class for DDD entities.
 * <p>
 * An entity is defined by its identity: two entities are equal when they have the same concrete class and the same
 * id, whatever their other attributes.
 *
 * @param <ID> the identifier type
 */
public abstract class BaseEntity<ID> {

    private final ID id;

    protected BaseEntity(ID id) {
        this.id = Objects.requireNonNull(id, "id must not be null");
    }

    public ID getId() {
        return id;
    }

    @Override
    @SuppressWarnings("EqualsGetClass") // entities of different concrete classes are never equal
    public final boolean equals(@Nullable Object other) {
        if (this == other) {
            return true;
        }
        if (Objects.isNull(other) || getClass() != other.getClass()) {
            return false;
        }
        return id.equals(((BaseEntity<?>) other).id);
    }

    @Override
    public final int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[id=" + id + "]";
    }
}
