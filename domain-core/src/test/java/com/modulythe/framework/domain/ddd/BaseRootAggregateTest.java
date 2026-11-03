package com.modulythe.framework.domain.ddd;

import com.modulythe.framework.domain.event.BaseDomainEvent;
import com.modulythe.framework.domain.model.UniqueId;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class BaseRootAggregateTest {

    static class TestEvent extends BaseDomainEvent<TestEvent> {
        protected TestEvent() {
            super(TestEvent.class, DomainEventTypes.CREATED);
        }
    }

    static class TestAggregate extends BaseRootAggregate<TestAggregate, UniqueId> {
        protected TestAggregate(UniqueId id) {
            super(TestAggregate.class, id);
        }

        public void doSomething() {
            this.addDomainEvent(new TestEvent());
            this.recordModification();
        }
    }

    static final class ImmutableTestAggregate extends BaseRootAggregate<ImmutableTestAggregate, UniqueId> {
        private final String value;

        private ImmutableTestAggregate(UniqueId id, String value) {
            super(ImmutableTestAggregate.class, id);
            this.value = value;
        }

        Builder toBuilder() {
            return new Builder(this);
        }

        static final class Builder {
            private final UniqueId id;
            private String value;
            private long version = -1;
            private LocalDateTime lastModified;
            private String originalValue;
            private boolean copied;

            Builder(UniqueId id, String value) {
                this.id = id;
                this.value = value;
            }

            private Builder(ImmutableTestAggregate original) {
                this(original.getId(), original.value);
                this.version = original.version;
                this.lastModified = original.lastModified;
                this.originalValue = original.value;
                this.copied = true;
            }

            Builder value(String value) {
                this.value = value;
                return this;
            }

            Builder metadata(long version, LocalDateTime lastModified) {
                this.version = version;
                this.lastModified = lastModified;
                return this;
            }

            ImmutableTestAggregate build() {
                return construct(!copied || !Objects.equals(originalValue, value));
            }

            ImmutableTestAggregate reconstitute() {
                Objects.requireNonNull(lastModified, "lastModified cannot be null");
                return construct(false);
            }

            private ImmutableTestAggregate construct(boolean modified) {
                ImmutableTestAggregate aggregate = new ImmutableTestAggregate(id, value);
                if (Objects.nonNull(lastModified)) {
                    aggregate.restoreMetadata(version, lastModified);
                }
                aggregate.recordModification(modified);
                return aggregate;
            }
        }
    }

    @Test
    void testDomainEvents() {
        TestAggregate aggregate = new TestAggregate(UniqueId.generate());
        assertTrue(aggregate.getDomainEvents().isEmpty());

        aggregate.doSomething();
        assertEquals(1, aggregate.getDomainEvents().size());
        assertInstanceOf(TestEvent.class, aggregate.getDomainEvents().get(0));

        aggregate.clearEvents();
        assertTrue(aggregate.getDomainEvents().isEmpty());
    }

    @Test
    void testVersioning() {
        TestAggregate aggregate = new TestAggregate(UniqueId.generate());
        assertEquals(-1, aggregate.getVersion());
    }

    @Test
    void newAggregateHasCreationTimestamp() {
        LocalDateTime before = LocalDateTime.now();
        ImmutableTestAggregate aggregate = new ImmutableTestAggregate.Builder(UniqueId.generate(), "initial").build();
        LocalDateTime after = LocalDateTime.now();

        assertEquals(-1, aggregate.getVersion());
        assertFalse(aggregate.getLastModified().isBefore(before));
        assertFalse(aggregate.getLastModified().isAfter(after));
    }

    @Test
    void reconstitutionPreservesMetadata() {
        UniqueId id = UniqueId.generate();
        LocalDateTime lastModified = LocalDateTime.of(2020, 1, 2, 3, 4);

        ImmutableTestAggregate aggregate = new ImmutableTestAggregate.Builder(id, "initial")
                .metadata(7, lastModified)
                .reconstitute();

        assertEquals(id, aggregate.getId());
        assertEquals(7, aggregate.getVersion());
        assertEquals(lastModified, aggregate.getLastModified());
        assertEquals("initial", aggregate.value);
    }

    @Test
    void unchangedCopyPreservesMetadata() {
        LocalDateTime lastModified = LocalDateTime.of(2020, 1, 2, 3, 4);
        ImmutableTestAggregate original = new ImmutableTestAggregate.Builder(UniqueId.generate(), "initial")
                .metadata(7, lastModified)
                .reconstitute();

        ImmutableTestAggregate copy = original.toBuilder().value("temporary").value("initial").build();

        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId());
        assertEquals(7, copy.getVersion());
        assertEquals(lastModified, copy.getLastModified());
    }

    @Test
    void modifiedCopyRecordsModificationWithoutChangingOriginal() {
        LocalDateTime lastModified = LocalDateTime.of(2020, 1, 2, 3, 4);
        ImmutableTestAggregate original = new ImmutableTestAggregate.Builder(UniqueId.generate(), "initial")
                .metadata(7, lastModified)
                .reconstitute();

        LocalDateTime before = LocalDateTime.now();
        ImmutableTestAggregate modified = original.toBuilder().value("updated").build();
        LocalDateTime after = LocalDateTime.now();

        assertNotSame(original, modified);
        assertEquals(original.getId(), modified.getId());
        assertEquals(7, modified.getVersion());
        assertEquals("initial", original.value);
        assertEquals(lastModified, original.getLastModified());
        assertEquals("updated", modified.value);
        assertFalse(modified.getLastModified().isBefore(before));
        assertFalse(modified.getLastModified().isAfter(after));
    }

    @Test
    void restoringNullTimestampFailsWithoutChangingMetadata() {
        TestAggregate aggregate = new TestAggregate(UniqueId.generate());
        LocalDateTime lastModified = aggregate.getLastModified();

        assertThrows(NullPointerException.class, () -> aggregate.restoreMetadata(7, null));
        assertEquals(-1, aggregate.getVersion());
        assertEquals(lastModified, aggregate.getLastModified());
    }

    @Test
    void reconstitutionRequiresTimestamp() {
        ImmutableTestAggregate.Builder builder = new ImmutableTestAggregate.Builder(UniqueId.generate(), "initial");

        assertThrows(NullPointerException.class, builder::reconstitute);
    }

    @Test
    void legacyRecordModificationStillUpdatesTimestamp() {
        TestAggregate aggregate = new TestAggregate(UniqueId.generate());
        LocalDateTime lastModified = LocalDateTime.of(2020, 1, 2, 3, 4);
        aggregate.restoreMetadata(7, lastModified);

        aggregate.doSomething();

        assertTrue(aggregate.getLastModified().isAfter(lastModified));
        assertEquals(7, aggregate.getVersion());
    }

    @Test
    void testToString() {
        TestAggregate aggregate = new TestAggregate(UniqueId.generate());
        assertNotNull(aggregate.toString());
        assertTrue(aggregate.toString().contains("BaseAggregateRoot"));
    }
}
