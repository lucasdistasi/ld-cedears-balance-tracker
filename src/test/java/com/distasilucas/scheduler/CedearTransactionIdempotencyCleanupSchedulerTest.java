package com.distasilucas.scheduler;

import com.distasilucas.repository.CedearTransactionIdempotencyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CedearTransactionIdempotencyCleanupSchedulerTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-03-19T10:20:00Z"), ZoneOffset.UTC);

    @Mock
    private CedearTransactionIdempotencyRepository idempotencyRepository;

    private CedearTransactionIdempotencyCleanupScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new CedearTransactionIdempotencyCleanupScheduler(FIXED_CLOCK, idempotencyRepository, 3);
    }

    @Test
    void shouldDeleteRecordsCreatedAtLeastThreeDaysAgo() {
        scheduler.run();

        verify(idempotencyRepository).deleteCreatedAtOrBefore(LocalDateTime.of(2026, 3, 16, 10, 20));
    }

    @Test
    void shouldUseConfiguredRetentionPeriod() {
        var schedulerWithCustomRetention = new CedearTransactionIdempotencyCleanupScheduler(
                FIXED_CLOCK,
                idempotencyRepository,
                5
        );

        schedulerWithCustomRetention.run();

        verify(idempotencyRepository).deleteCreatedAtOrBefore(LocalDateTime.of(2026, 3, 14, 10, 20));
    }
}
