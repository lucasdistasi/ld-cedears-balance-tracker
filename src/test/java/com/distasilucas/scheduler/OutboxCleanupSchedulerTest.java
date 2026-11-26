package com.distasilucas.scheduler;

import com.distasilucas.repository.OutboxEventRepository;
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
class OutboxCleanupSchedulerTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-03-19T10:20:00Z"), ZoneOffset.UTC);

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private OutboxCleanupScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new OutboxCleanupScheduler(FIXED_CLOCK, outboxEventRepository, 3);
    }

    @Test
    void shouldDeleteRecordsCreatedAtLeastThreeDaysAgo() {
        scheduler.run();

        verify(outboxEventRepository).deleteCreatedAtOrBefore(LocalDateTime.of(2026, 3, 16, 10, 20));
    }

    @Test
    void shouldUseConfiguredRetentionPeriod() {
        var schedulerWithCustomRetention = new OutboxCleanupScheduler(FIXED_CLOCK, outboxEventRepository, 5);

        schedulerWithCustomRetention.run();

        verify(outboxEventRepository).deleteCreatedAtOrBefore(LocalDateTime.of(2026, 3, 14, 10, 20));
    }
}
