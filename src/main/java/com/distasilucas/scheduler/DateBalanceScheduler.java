package com.distasilucas.scheduler;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.service.CacheService;
import com.distasilucas.service.CedearService;
import com.distasilucas.service.DateBalanceService;
import com.distasilucas.service.InsightsService;
import com.distasilucas.service.external.CedearsServiceClient;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.cdi.SchedulerLock;

import java.math.BigDecimal;
import java.util.stream.Collectors;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class DateBalanceScheduler {

    private final CedearService cedearService;
    private final InsightsService insightsService;
    private final DateBalanceService dateBalanceService;
    private final CedearsServiceClient cedearsServiceClient;
    private final CacheService cacheService;

    @SchedulerLock(name = "date-balance-scheduler", lockAtMostFor = "10m")
    @Scheduled(every = "${scheduler.date-balance.every}", delayed = "${scheduler.date-balance.delayed}")
    public void run() {
        log.info("Running cron to upsert date balance");
        var userCedears = cedearService.findAll();

        if (!userCedears.isEmpty()) {
            var userCedearsTickers = userCedears.stream()
                    .map(CedearEntity::getTicker)
                    .toList();
            var cedearsMap = cedearsServiceClient.findAllByTickers(userCedearsTickers)
                    .stream()
                    .collect(Collectors.toMap(CedearClientResponse::ticker, cedear -> cedear));

            var balance = insightsService.calculateTotalBalances(userCedears, cedearsMap);
            var arsTotalBalance = balance.getKey();
            var usdTotalBalance = balance.getValue();

            dateBalanceService.upsert(arsTotalBalance, usdTotalBalance);
            cacheService.invalidateInsightsCachesOnDateBalanceUpdate();
        } else {
            log.debug("No cedears found");

            dateBalanceService.upsert(BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }
}
