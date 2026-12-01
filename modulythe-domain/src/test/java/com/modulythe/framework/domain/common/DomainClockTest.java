package com.modulythe.framework.domain.common;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class DomainClockTest {

    @AfterEach
    void resetClock() {
        DomainClock.reset();
    }

    @Test
    void usesTheProvidedClock() {
        Instant instant = Instant.parse("2026-12-01T12:00:00Z");

        DomainClock.use(Clock.fixed(instant, ZoneOffset.UTC));

        assertThat(DomainClock.now()).isEqualTo(instant);
    }

    @Test
    void resetGoesBackToTheSystemClock() {
        DomainClock.use(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

        DomainClock.reset();

        assertThat(DomainClock.now()).isAfter(Instant.EPOCH);
    }

    @Test
    void rejectsANullClock() {
        assertThatNullPointerException().isThrownBy(() -> DomainClock.use(null));
    }
}
