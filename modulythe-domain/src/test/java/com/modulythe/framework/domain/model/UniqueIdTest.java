package com.modulythe.framework.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static com.modulythe.framework.domain.BusinessErrorAssertions.assertBusinessError;
import static com.modulythe.framework.domain.exception.ErrorCategory.VALIDATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class UniqueIdTest {

    private static final String CANONICAL = "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11";

    @Test
    void generatedIdsAreUnique() {
        assertThat(UniqueId.generate()).isNotEqualTo(UniqueId.generate());
    }

    @Test
    void rebuildsFromItsCanonicalForm() {
        UniqueId id = UniqueId.of(CANONICAL);

        assertThat(id.getValue()).isEqualTo(CANONICAL);
        assertThat(id.getUuid()).isEqualTo(UUID.fromString(CANONICAL));
        assertThat(id).hasToString(CANONICAL);
    }

    @Test
    void textFormIsCaseInsensitiveAndNormalized() {
        UniqueId upperCase = UniqueId.of(CANONICAL.toUpperCase());

        assertThat(upperCase).isEqualTo(UniqueId.of(CANONICAL)).hasSameHashCodeAs(UniqueId.of(CANONICAL));
        assertThat(upperCase.getValue()).isEqualTo(CANONICAL);
    }

    @Test
    void rebuildsFromAUuid() {
        UUID uuid = UUID.randomUUID();

        assertThat(UniqueId.of(uuid).getUuid()).isEqualTo(uuid);
        assertThat(UniqueId.of(uuid)).isEqualTo(UniqueId.of(uuid.toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1-1-1-1-1", "not-a-uuid", "a0eebc999c0b4ef8bb6d6bb9bd380a11", CANONICAL + "-00"})
    void rejectsNonCanonicalValues(String value) {
        assertBusinessError(() -> UniqueId.of(value), VALIDATION, "UNIQUE_ID_INVALID_FORMAT");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsBlankValues(String value) {
        assertBusinessError(() -> UniqueId.of(value), VALIDATION, "UNIQUE_ID_EMPTY");
    }

    @Test
    void uuidIsRequired() {
        assertThatNullPointerException().isThrownBy(() -> UniqueId.of((UUID) null));
    }
}
