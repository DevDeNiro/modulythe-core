package com.modulythe.framework.domain.event;

import com.modulythe.framework.domain.common.DomainClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class BaseDomainEventTest {

    static final class OrderPlaced extends BaseDomainEvent {
    }

    @AfterEach
    void resetClock() {
        DomainClock.reset();
    }

    @Test
    void eachEventHasItsOwnId() {
        assertThat(new OrderPlaced().getEventId()).isNotEqualTo(new OrderPlaced().getEventId());
    }

    @Test
    void occurrenceTimeComesFromTheDomainClock() {
        Instant now = Instant.parse("2026-03-01T08:30:00Z");
        DomainClock.use(Clock.fixed(now, ZoneOffset.UTC));

        assertThat(new OrderPlaced().getOccurredOn()).isEqualTo(now);
    }

    @Test
    void toStringShowsTheEventTypeAndId() {
        OrderPlaced event = new OrderPlaced();

        assertThat(event.toString()).startsWith("OrderPlaced[eventId=" + event.getEventId());
    }
}
