package com.distasilucas.scheduler;

import com.distasilucas.repository.OutboxEventRepository;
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
public class OutboxCleanupScheduler {

    private final Clock clock;
    private final OutboxEventRepository outboxEventRepository;
    private final long retentionDays;

    @Inject
    public OutboxCleanupScheduler(
            Clock clock,
            OutboxEventRepository outboxEventRepository,
            @ConfigProperty(name = "scheduler.outbox-cleanup.retention-days", defaultValue = "3") long retentionDays
    ) {
        this.clock = clock;
        this.outboxEventRepository = outboxEventRepository;
        this.retentionDays = retentionDays;
    }

    @Transactional
    @SchedulerLock(name = "outbox-cleanup-scheduler", lockAtMostFor = "10m")
    @Scheduled(every = "${scheduler.outbox-cleanup.every}", delayed = "${scheduler.outbox-cleanup.delayed}")
    public void run() {
        var cutoff = LocalDateTime.now(clock).minusDays(retentionDays);
        var deletedCount = outboxEventRepository.deleteCreatedAtOrBefore(cutoff);
        log.info("Deleted {} outbox records created at or before {}", deletedCount, cutoff);
    }
}
