package com.modulythe.framework.domain.ddd;

import com.modulythe.framework.domain.common.DomainClock;
import com.modulythe.framework.domain.event.BaseDomainEvent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Base class for DDD aggregate roots, designed for immutable aggregates.
 * <p>
 * Recommended pattern: a private constructor, a builder, and behaviours returning a new instance built from
 * {@code toBuilder()}. The builder:
 * <ul>
 *     <li>calls {@link #inheritFrom(BaseAggregateRoot)} when it copies a previous instance, to keep its version, its
 *     last modification date and its pending domain events;</li>
 *     <li>calls {@link #restoreMetadata(long, Instant)} when it rehydrates a persisted aggregate;</li>
 *     <li>calls {@link #recordModification()} in {@code build()} when the business state changes.</li>
 * </ul>
 * Equality comes from {@link BaseEntity}: it only depends on the identity, never on the version or the events.
 *
 * @param <ID> the identifier type
 */
public abstract class BaseAggregateRoot<ID> extends BaseEntity<ID> {

    /**
     * Version of an aggregate that has never been persisted.
     */
    public static final long NEW_VERSION = -1;

    private final List<BaseDomainEvent> domainEvents = new ArrayList<>();
    private long version = NEW_VERSION;
    private Instant lastModified;

    protected BaseAggregateRoot(ID id) {
        super(id);
        this.lastModified = DomainClock.now();
    }

    /**
     * Restores the metadata of a persisted aggregate, without recording a modification.
     */
    protected final void restoreMetadata(long version, Instant lastModified) {
        this.version = version;
        this.lastModified = Objects.requireNonNull(lastModified, "lastModified must not be null");
    }

    /**
     * Copies the metadata and the pending domain events of the previous instance of this aggregate.
     *
     * @throws IllegalArgumentException if {@code previous} is another aggregate
     */
    protected final void inheritFrom(BaseAggregateRoot<ID> previous) {
        if (!getId().equals(previous.getId())) {
            throw new IllegalArgumentException("Cannot inherit from another aggregate: " + previous);
        }
        restoreMetadata(previous.version, previous.lastModified);
        domainEvents.addAll(previous.domainEvents);
    }

    /**
     * Records that the business state changed now.
     */
    protected final void recordModification() {
        lastModified = DomainClock.now();
    }

    /**
     * Records a modification only when {@code modified} is {@code true}, e.g. to keep the date of an unchanged copy.
     */
    protected final void recordModification(boolean modified) {
        if (modified) {
            recordModification();
        }
    }

    protected final void addDomainEvent(BaseDomainEvent event) {
        domainEvents.add(Objects.requireNonNull(event, "event must not be null"));
    }

    /**
     * Returns the domain events recorded since the aggregate was loaded, oldest first.
     */
    public List<BaseDomainEvent> getDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public long getVersion() {
        return version;
    }

    public Instant getLastModified() {
        return lastModified;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[id=" + getId() + ", version=" + version + "]";
    }
}
