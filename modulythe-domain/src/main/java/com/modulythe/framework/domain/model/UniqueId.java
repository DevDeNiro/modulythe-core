package com.modulythe.framework.domain.model;

import com.modulythe.framework.domain.ddd.BaseValueObject;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Identifier backed by a {@link UUID}.
 * <p>
 * {@link #generate()} creates a new random id. {@link #of(String)} and {@link #of(UUID)} rebuild an existing one; the
 * text form must be a canonical UUID ({@code 8-4-4-4-12} hexadecimal digits, case-insensitive).
 */
public final class UniqueId extends BaseValueObject {

    private final UUID value;

    private UniqueId(UUID value) {
        this.value = value;
    }

    public static UniqueId generate() {
        return new UniqueId(UUID.randomUUID());
    }

    public static UniqueId of(UUID value) {
        return new UniqueId(Objects.requireNonNull(value, "value must not be null"));
    }

    /**
     * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if the value is blank or is not a
     *                           canonical UUID
     */
    public static UniqueId of(@Nullable String value) {
        if (StringUtils.isBlank(value)) {
            throw BusinessException.of(ErrorCategory.VALIDATION, "UNIQUE_ID_EMPTY", "UniqueId must not be blank");
        }
        return new UniqueId(parseCanonical(value));
    }

    /**
     * Returns the canonical, lowercase text form.
     */
    public String getValue() {
        return value.toString();
    }

    public UUID getUuid() {
        return value;
    }

    private static UUID parseCanonical(String value) {
        try {
            UUID uuid = UUID.fromString(value);
            if (uuid.toString().equalsIgnoreCase(value)) {
                return uuid;
            }
        } catch (IllegalArgumentException e) {
            // Not a UUID at all: reported below, like a non-canonical one.
        }
        throw BusinessException.of(ErrorCategory.VALIDATION, "UNIQUE_ID_INVALID_FORMAT",
                "UniqueId must be a canonical UUID");
    }

    @Override
    protected List<UUID> attributesToIncludeInEqualityCheck() {
        return List.of(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
