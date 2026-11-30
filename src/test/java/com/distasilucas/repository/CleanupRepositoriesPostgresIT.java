package com.distasilucas.repository;

import com.distasilucas.AbstractRedisIntegrationTest;
import com.distasilucas.config.PostgresTestProfile;
import com.distasilucas.config.PostgresTestResource;
import com.distasilucas.entity.CedearTransactionIdempotencyEntity;
import com.distasilucas.entity.OutboxEntity;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
@TestProfile(PostgresTestProfile.class)
@QuarkusTestResource(value = PostgresTestResource.class, restrictToAnnotatedClass = true)
class CleanupRepositoriesPostgresIT extends AbstractRedisIntegrationTest {

    @Inject
    CedearTransactionIdempotencyRepository idempotencyRepository;

    @Inject
    OutboxEventRepository outboxRepository;

    private static final LocalDateTime CUTOFF = LocalDateTime.of(2026, 3, 16, 10, 20);

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            idempotencyRepository.deleteAll();
            outboxRepository.deleteAll();
        });
    }

    @Test
    void shouldDeleteIdempotencyRecordsAtOrBeforeCutoffAndRetainNewerRecords() {
        QuarkusTransaction.requiringNew().run(() -> {
            idempotencyRepository.persist(new CedearTransactionIdempotencyEntity(
                    "older-key",
                    "req-a",
                    CUTOFF.minusSeconds(1)
            ));
            idempotencyRepository.persist(new CedearTransactionIdempotencyEntity(
                    "cutoff-key",
                    "req-b",
                    CUTOFF
            ));
            idempotencyRepository.persist(new CedearTransactionIdempotencyEntity(
                    "newer-key",
                    "req-c",
                    CUTOFF.plusSeconds(1)
            ));
        });

        var deletedCount = QuarkusTransaction.requiringNew()
                .call(() -> idempotencyRepository.deleteCreatedAtOrBefore(CUTOFF));
        var remaining = QuarkusTransaction.requiringNew()
                .call(idempotencyRepository::listAll);

        assertEquals(2L, deletedCount);
        assertEquals(1, remaining.size());
        assertEquals("newer-key", remaining.getFirst().getIdempotencyKey());
    }

    @Test
    void shouldDeleteOutboxRecordsAtOrBeforeCutoffAndRetainNewerRecords() {
        QuarkusTransaction.requiringNew().run(() -> {
            outboxRepository.persist(outboxEntity(CUTOFF.minusSeconds(1)));
            outboxRepository.persist(outboxEntity(CUTOFF));
            outboxRepository.persist(outboxEntity(CUTOFF.plusSeconds(1)));
        });

        var deletedCount = QuarkusTransaction.requiringNew()
                .call(() -> outboxRepository.deleteCreatedAtOrBefore(CUTOFF));
        var remaining = QuarkusTransaction.requiringNew()
                .call(outboxRepository::listAll);

        assertEquals(2L, deletedCount);
        assertEquals(1, remaining.size());
        assertEquals(CUTOFF.plusSeconds(1), remaining.getFirst().getCreatedAt());
    }

    private OutboxEntity outboxEntity(LocalDateTime createdAt) {
        return new OutboxEntity("topic", "aggregate", "type", "{}", createdAt);
    }
}
