package com.modulythe.framework.domain.common;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/**
 * Source of time for the domain.
 * <p>
 * Uses the system UTC clock by default. Tests can pin the time with {@link #use(Clock)}, then call {@link #reset()}.
 */
public final class DomainClock {

    private static volatile Clock clock = Clock.systemUTC();

    private DomainClock() {
    }

    public static Instant now() {
        return clock.instant();
    }

    public static void use(Clock newClock) {
        clock = Objects.requireNonNull(newClock, "clock must not be null");
    }

    public static void reset() {
        clock = Clock.systemUTC();
    }
}
