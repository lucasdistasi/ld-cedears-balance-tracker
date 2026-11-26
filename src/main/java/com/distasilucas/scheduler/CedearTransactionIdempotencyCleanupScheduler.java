package com.distasilucas.scheduler;

import com.distasilucas.repository.CedearTransactionIdempotencyRepository;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.cdi.SchedulerLock;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@ApplicationScoped
public class CedearTransactionIdempotencyCleanupScheduler {

    private final Clock clock;
    private final CedearTransactionIdempotencyRepository idempotencyRepository;
    private final long retentionDays;

    @Inject
    public CedearTransactionIdempotencyCleanupScheduler(
            Clock clock,
            CedearTransactionIdempotencyRepository idempotencyRepository,
            @ConfigProperty(name = "scheduler.idempotency-cleanup.retention-days", defaultValue = "3") long retentionDays
    ) {
        this.clock = clock;
        this.idempotencyRepository = idempotencyRepository;
        this.retentionDays = retentionDays;
    }

    @Transactional
    @SchedulerLock(name = "cedear-transaction-idempotency-cleanup-scheduler", lockAtMostFor = "10m")
    @Scheduled(every = "${scheduler.idempotency-cleanup.every}", delayed = "${scheduler.idempotency-cleanup.delayed}")
    public void run() {
        var cutoff = LocalDateTime.now(clock).minusDays(retentionDays);
        var deletedCount = idempotencyRepository.deleteCreatedAtOrBefore(cutoff);
        log.info("Deleted {} idempotency records created at or before {}", deletedCount, cutoff);
    }
}
