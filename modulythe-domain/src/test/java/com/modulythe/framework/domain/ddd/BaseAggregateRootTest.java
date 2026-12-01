package com.modulythe.framework.domain.ddd;

import com.modulythe.framework.domain.common.DomainClock;
import com.modulythe.framework.domain.event.BaseDomainEvent;
import com.modulythe.framework.domain.model.UniqueId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BaseAggregateRootTest {

    private static final Instant CREATED = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

    @AfterEach
    void resetClock() {
        DomainClock.reset();
    }

    private static void clockAt(Instant instant) {
        DomainClock.use(Clock.fixed(instant, ZoneOffset.UTC));
    }

    static final class AccountRenamed extends BaseDomainEvent {
    }

    /**
     * Immutable aggregate written like the applications do: private constructor, builder and toBuilder().
     */
    static final class Account extends BaseAggregateRoot<UniqueId> {

        private final String name;

        private Account(UniqueId id, String name) {
            super(id);
            this.name = name;
        }

        static Account create(String name) {
            return new Builder(UniqueId.generate()).name(name).build();
        }

        static Account rehydrate(UniqueId id, String name, long version, Instant lastModified) {
            return new Builder(id).name(name).rehydrate(version, lastModified);
        }

        Account rename(String newName) {
            Account renamed = toBuilder().name(newName).build();
            renamed.addDomainEvent(new AccountRenamed());
            return renamed;
        }

        Builder toBuilder() {
            return new Builder(this);
        }

        static final class Builder {
            private final UniqueId id;
            private final Account previous;
            private String name;

            Builder(UniqueId id) {
                this.id = id;
                this.previous = null;
            }

            Builder(Account previous) {
                this.id = previous.getId();
                this.previous = previous;
                this.name = previous.name;
            }

            Builder name(String name) {
                this.name = name;
                return this;
            }

            Account build() {
                Account account = new Account(id, name);
                if (Objects.isNull(previous)) {
                    account.recordModification();
                } else {
                    account.inheritFrom(previous);
                    account.recordModification(!previous.name.equals(name));
                }
                return account;
            }

            Account rehydrate(long version, Instant lastModified) {
                Account account = new Account(id, name);
                account.restoreMetadata(version, lastModified);
                return account;
            }
        }
    }

    @Test
    void newAggregateIsUnversionedTimestampedAndWithoutEvents() {
        clockAt(CREATED);

        Account account = Account.create("main");

        assertThat(account.getVersion()).isEqualTo(BaseAggregateRoot.NEW_VERSION);
        assertThat(account.getLastModified()).isEqualTo(CREATED);
        assertThat(account.getDomainEvents()).isEmpty();
    }

    @Test
    void rehydrationRestoresTheMetadataWithoutRecordingAModification() {
        clockAt(NOW);

        Account account = Account.rehydrate(UniqueId.generate(), "main", 7, CREATED);

        assertThat(account.getVersion()).isEqualTo(7);
        assertThat(account.getLastModified()).isEqualTo(CREATED);
    }

    @Test
    void behaviourReturnsAModifiedCopyAndLeavesTheOriginalUntouched() {
        Account original = Account.rehydrate(UniqueId.generate(), "main", 7, CREATED);
        clockAt(NOW);

        Account renamed = original.rename("savings");

        assertThat(renamed).isNotSameAs(original);
        assertThat(renamed.name).isEqualTo("savings");
        assertThat(renamed.getVersion()).isEqualTo(7);
        assertThat(renamed.getLastModified()).isEqualTo(NOW);
        assertThat(renamed.getDomainEvents()).singleElement().isInstanceOf(AccountRenamed.class);
        assertThat(original.name).isEqualTo("main");
        assertThat(original.getLastModified()).isEqualTo(CREATED);
        assertThat(original.getDomainEvents()).isEmpty();
    }

    @Test
    void unchangedCopyKeepsTheLastModificationDate() {
        Account original = Account.rehydrate(UniqueId.generate(), "main", 7, CREATED);
        clockAt(NOW);

        Account copy = original.toBuilder().name("main").build();

        assertThat(copy.getLastModified()).isEqualTo(CREATED);
    }

    @Test
    void pendingEventsAreCarriedOverToTheNextInstance() {
        Account account = Account.create("main").rename("savings").rename("holidays");

        assertThat(account.getDomainEvents()).hasSize(2).allMatch(AccountRenamed.class::isInstance);
    }

    @Test
    void equalityOnlyDependsOnTheIdentity() {
        Account original = Account.rehydrate(UniqueId.generate(), "main", 7, CREATED);
        Set<Account> accounts = new HashSet<>(Set.of(original));

        Account renamed = original.rename("savings");

        assertThat(renamed).isEqualTo(original).hasSameHashCodeAs(original);
        assertThat(accounts).contains(renamed);
    }

    @Test
    void inheritFromRejectsAnotherAggregate() {
        Account account = Account.create("main");
        Account other = Account.create("other");

        assertThatIllegalArgumentException().isThrownBy(() -> account.inheritFrom(other));
    }

    @Test
    void restoringTheMetadataRequiresALastModificationDate() {
        Account account = Account.create("main");

        assertThatNullPointerException().isThrownBy(() -> account.restoreMetadata(1, null));
    }

    @Test
    void domainEventsAreReadOnlyAndNotNull() {
        Account account = Account.create("main");

        assertThatThrownBy(() -> account.getDomainEvents().add(new AccountRenamed()))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatNullPointerException().isThrownBy(() -> account.addDomainEvent(null));
    }

    @Test
    void toStringShowsTheIdAndTheVersion() {
        Account account = Account.rehydrate(UniqueId.generate(), "main", 3, CREATED);

        assertThat(account).hasToString("Account[id=" + account.getId() + ", version=3]");
    }
}
