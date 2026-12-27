package com.modulythe.framework.domain.ddd;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * Base class for immutable DDD value objects.
 * <p>
 * A value object is defined by its attributes: two value objects are equal when they have the same concrete class and
 * the same {@link #attributesToIncludeInEqualityCheck() attributes}.
 */
public abstract class BaseValueObject {

    /**
     * Returns the attributes defining this value object, always in the same order.
     */
    protected abstract List<? extends @Nullable Object> attributesToIncludeInEqualityCheck();

    @Override
    @SuppressWarnings("EqualsGetClass") // value objects of different concrete classes are never equal
    public final boolean equals(@Nullable Object other) {
        if (this == other) {
            return true;
        }
        if (Objects.isNull(other) || getClass() != other.getClass()) {
            return false;
        }
        return attributesToIncludeInEqualityCheck()
                .equals(((BaseValueObject) other).attributesToIncludeInEqualityCheck());
    }

    @Override
    public final int hashCode() {
        return attributesToIncludeInEqualityCheck().hashCode();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + attributesToIncludeInEqualityCheck();
    }
}
