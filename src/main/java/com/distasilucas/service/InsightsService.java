package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.TotalBalanceResponse;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.LastDayMoneyChange;
import com.distasilucas.model.response.insights.LastDayPercentageChange;
import com.distasilucas.service.external.CedearsServiceClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@ApplicationScoped
public class InsightsService {

    private final CedearService cedearService;
    private final CedearsServiceClient cedearsServiceClient;
    private final DateBalanceService dateBalanceService;
    private final Clock clock;

    @Inject
    public InsightsService(
            CedearService cedearService,
            CedearsServiceClient cedearsServiceClient,
            DateBalanceService dateBalanceService,
            Clock clock
    ) {
        this.cedearService = cedearService;
        this.cedearsServiceClient = cedearsServiceClient;
        this.dateBalanceService = dateBalanceService;
        this.clock = clock;
    }

    public List<CedearsInsightsResponse> retrieveAllCedearsInsights() {
        log.info("Retrieving all cedears insights");
        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return Collections.emptyList();
        }

        var ownedCedearsIds = cedears.stream()
                .map(CedearEntity::getTicker)
                .collect(Collectors.toUnmodifiableSet());
        var cedearsMap = cedearsServiceClient.findAllByTickers(ownedCedearsIds)
                .stream()
                .collect(Collectors.toMap(CedearClientResponse::ticker, Function.identity()));
        var totalBalance = calculateTotalBalances(cedears, cedearsMap);

        return cedears.stream()
                .map(ownedCedear -> {
                    var cedear = cedearsMap.get(ownedCedear.getTicker());
                    var price = cedear.price();
                    var lastDayChange = cedear.lastDayChange();
                    var cedearArsBalance = calculateBalance(price.ars(), ownedCedear.getQuantity());
                    var cedearUsdBalance = calculateBalance(price.usd(), ownedCedear.getQuantity());
                    var percentage = calculatePercentage(cedearUsdBalance, totalBalance.getValue());

                    return new CedearsInsightsResponse(
                            ownedCedear.getTicker(),
                            ownedCedear.getQuantity(),
                            percentage,
                            new Balance(cedearArsBalance, cedearUsdBalance),
                            new CurrentPrice(price.ars(), price.usd()),
                            new LastDayPercentageChange(lastDayChange.ars(), lastDayChange.usd()),
                            cedear.ratio()
                    );
                })
                .sorted(Comparator.comparing(response -> new BigDecimal(response.balance().usd()), Comparator.reverseOrder()))
                .toList();
    }

    public Map.Entry<BigDecimal, BigDecimal> calculateTotalBalances(List<CedearEntity> userCedears, Map<String, CedearClientResponse> cedearsMap) {
        var arsTotalBalance = BigDecimal.ZERO;
        var usdTotalBalance = BigDecimal.ZERO;

        for (var cedear : userCedears) {
            var cedearPrice = cedearsMap.get(cedear.getTicker());
            var arsBalance = new BigDecimal(cedearPrice.price().ars())
                    .multiply(BigDecimal.valueOf(cedear.getQuantity()));
            var usdBalance = new BigDecimal(cedearPrice.price().usd())
                    .multiply(BigDecimal.valueOf(cedear.getQuantity()));

            arsTotalBalance = arsTotalBalance.add(arsBalance);
            usdTotalBalance = usdTotalBalance.add(usdBalance);
        }

        arsTotalBalance = arsTotalBalance.setScale(2, RoundingMode.HALF_UP);
        usdTotalBalance = usdTotalBalance.setScale(2, RoundingMode.HALF_UP);

        return new AbstractMap.SimpleImmutableEntry<>(arsTotalBalance, usdTotalBalance);
    }

    public BalanceSummaryResponse retrieveTotalBalance() {
        log.info("Retrieving total ARS & USD balance");

        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return BalanceSummaryResponse.zero();
        }

        var tickers = cedears.stream()
                .map(CedearEntity::getTicker)
                .collect(Collectors.toUnmodifiableSet());
        var prices = cedearsServiceClient.retrieveCedearPrices(tickers);

        var accArs = BigDecimal.ZERO;
        var accUsd = BigDecimal.ZERO;

        for (var cedear : cedears) {
            var price = prices.get(cedear.getTicker());

            if (price == null) {
                log.warn("No price found for ticker {}, skipping", cedear.getTicker());
                continue;
            }

            accArs = accArs.add(price.ars().multiply(BigDecimal.valueOf(cedear.getQuantity())));
            accUsd = accUsd.add(price.usd().multiply(BigDecimal.valueOf(cedear.getQuantity())));
        }

        var totalArs = accArs.setScale(2, RoundingMode.HALF_UP);
        var totalUsd = accUsd.setScale(2, RoundingMode.HALF_UP);

        var yesterday = LocalDate.now(clock).minusDays(1);
        var prevBalance = dateBalanceService.findByDate(yesterday);
        var prevArs = prevBalance.map(DateBalanceEntity::getBalance).orElse(BigDecimal.ZERO);
        var prevUsd = prevBalance.map(DateBalanceEntity::getUsdBalance).orElse(BigDecimal.ZERO);
        var lastDayChange = new LastDayPercentageChange(
                calculateDayChange(totalArs, prevArs),
                calculateDayChange(totalUsd, prevUsd)
        );
        var lastDayMoneyChange = new LastDayMoneyChange(
                totalArs.subtract(prevArs).setScale(2, RoundingMode.HALF_UP),
                totalUsd.subtract(prevUsd).setScale(2, RoundingMode.HALF_UP)
        );
        var totalBalanceResponse = new TotalBalanceResponse(totalArs, totalUsd);

        return new BalanceSummaryResponse(totalBalanceResponse, lastDayChange, lastDayMoneyChange);
    }

    public Optional<CedearTopGainerResponse> findTop24hGainer() {
        log.info("Retrieving top 24h gainer for owned cedears");

        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return Optional.empty();
        }

        var tickers = cedears.stream()
                .map(CedearEntity::getTicker)
                .toList();

        return Optional.of(cedearsServiceClient.findTop24hGainer(tickers));
    }

    private BigDecimal calculateBalance(String price, Long quantity) {
        return new BigDecimal(price)
                .multiply(new BigDecimal(quantity))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private double calculatePercentage(BigDecimal cedearUSDBalance, BigDecimal totalUSDBalance) {
        return cedearUSDBalance
                .multiply(new BigDecimal("100"))
                .divide(totalUSDBalance, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private BigDecimal calculateDayChange(BigDecimal today, BigDecimal yesterday) {
        if (yesterday.compareTo(BigDecimal.ZERO) == 0) {
            return today.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : new BigDecimal("100.00");
        }

        return today.subtract(yesterday)
                .multiply(BigDecimal.valueOf(100))
                .divide(yesterday, 2, RoundingMode.HALF_UP);
    }
}
