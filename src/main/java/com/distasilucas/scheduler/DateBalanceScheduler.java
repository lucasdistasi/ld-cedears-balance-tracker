package com.distasilucas.scheduler;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.Cedear;
import com.distasilucas.service.CedearService;
import com.distasilucas.service.DateBalanceService;
import com.distasilucas.service.external.CedearsServiceClient;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.stream.Collectors;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class DateBalanceScheduler {

    private final CedearService cedearService;
    private final CedearsServiceClient cedearsServiceClient;
    private final DateBalanceService dateBalanceService;

    @Scheduled(every = "30m", delayed = "10s")
    public void run() {
        log.info("Running cron to upsert date balance");
        var userCedears = cedearService.findAll();

        if (!userCedears.isEmpty()) {
            var userCedearsTickers = userCedears.stream()
                    .map(CedearEntity::getTicker)
                    .toList();
            var cedearPriceMap = cedearsServiceClient.findAllByTickers(userCedearsTickers)
                    .stream()
                    .collect(Collectors.toMap(Cedear::ticker, cedear -> cedear));

            var arsTotalBalance = BigDecimal.ZERO;
            var usdTotalBalance = BigDecimal.ZERO;

            for (var cedear : userCedears) {
                var cedearPrice = cedearPriceMap.get(cedear.getTicker());
                var arsBalance = new BigDecimal(cedearPrice.price().ars())
                        .multiply(BigDecimal.valueOf(cedear.getQuantity()));
                var usdBalance = new BigDecimal(cedearPrice.price().usd())
                        .multiply(BigDecimal.valueOf(cedear.getQuantity()));

                arsTotalBalance = arsTotalBalance.add(arsBalance);
                usdTotalBalance = usdTotalBalance.add(usdBalance);
            }

            arsTotalBalance = arsTotalBalance.setScale(2, RoundingMode.HALF_EVEN);
            usdTotalBalance = usdTotalBalance.setScale(2, RoundingMode.HALF_EVEN);

            dateBalanceService.upsert(arsTotalBalance, usdTotalBalance);
        } else {
            log.info("No cedears found");
        }
    }
}
