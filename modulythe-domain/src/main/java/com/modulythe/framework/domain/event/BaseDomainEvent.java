package com.modulythe.framework.domain.event;

import com.modulythe.framework.domain.common.DomainClock;

import java.time.Instant;
import java.util.UUID;

/**
 * Base class for domain events: facts that happened in the domain, named in the past tense ({@code OrderPlaced}).
 * <p>
 * Each event gets a unique id and the time it occurred, read from {@link DomainClock}.
 */
public abstract class BaseDomainEvent {

    private final UUID eventId = UUID.randomUUID();
    private final Instant occurredOn = DomainClock.now();

    public UUID getEventId() {
        return eventId;
    }

    public Instant getOccurredOn() {
        return occurredOn;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[eventId=" + eventId + ", occurredOn=" + occurredOn + "]";
    }
}
