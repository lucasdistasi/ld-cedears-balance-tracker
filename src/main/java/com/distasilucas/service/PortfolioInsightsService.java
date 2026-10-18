package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.model.BalanceDistribution;
import com.distasilucas.model.BalanceShare;
import com.distasilucas.model.Currency;
import com.distasilucas.model.DateRange;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerBalanceResponse;
import com.distasilucas.model.response.insights.HistoricalBalanceResponse;
import com.distasilucas.model.response.insights.NetChange;
import com.distasilucas.model.response.insights.PercentageChange;
import com.distasilucas.model.response.insights.TopCedearResponse;
import com.distasilucas.service.external.CedearsServiceClient;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.distasilucas.constants.Constants.INSIGHTS_BALANCE_SUMMARY_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_HISTORICAL_BALANCE_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_TOP_CEDEARS_CACHE;

@Slf4j
@ApplicationScoped
public class PortfolioInsightsService {

    private static final int TOP_CEDEARS_LIMIT = 10;

    private final CedearService cedearService;
    private final CedearsServiceClient cedearsServiceClient;
    private final DateBalanceService dateBalanceService;
    private final Clock clock;

    @Inject
    public PortfolioInsightsService(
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

    @CacheResult(cacheName = INSIGHTS_BALANCE_SUMMARY_CACHE)
    public BalanceSummaryResponse retrieveBalanceSummary() {
        log.debug("Retrieving balance summary");

        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return BalanceSummaryResponse.zero();
        }

        var prices = fetchCedearPrices(cedears);
        var accArs = BigDecimal.ZERO;
        var accUsd = BigDecimal.ZERO;

        for (var cedear : cedears) {
            var price = resolveCedearPrice(prices.get(cedear.getTicker()), Currency.ARS, cedear.getTicker());
            var usdPrice = resolveCedearPrice(prices.get(cedear.getTicker()), Currency.USD, cedear.getTicker());

            accArs = accArs.add(price.multiply(BigDecimal.valueOf(cedear.getQuantity())));
            accUsd = accUsd.add(usdPrice.multiply(BigDecimal.valueOf(cedear.getQuantity())));
        }

        var totalArs = accArs.setScale(2, RoundingMode.HALF_UP);
        var totalUsd = accUsd.setScale(2, RoundingMode.HALF_UP);

        var yesterday = LocalDate.now(clock).minusDays(1);
        var prevBalance = dateBalanceService.findByDate(yesterday);
        var prevArs = prevBalance.map(DateBalanceEntity::getBalance).orElse(BigDecimal.ZERO);
        var prevUsd = prevBalance.map(DateBalanceEntity::getUsdBalance).orElse(BigDecimal.ZERO);
        var percentChange24h = new PercentageChange(
                calculateChange(totalArs, prevArs),
                calculateChange(totalUsd, prevUsd)
        );
        var netChange24h = new NetChange(
                totalArs.subtract(prevArs).setScale(2, RoundingMode.HALF_UP),
                totalUsd.subtract(prevUsd).setScale(2, RoundingMode.HALF_UP)
        );
        var balance = new Balance(totalArs, totalUsd);

        return new BalanceSummaryResponse(balance, netChange24h, percentChange24h);
    }

    @CacheResult(cacheName = INSIGHTS_TOP_CEDEARS_CACHE)
    public List<TopCedearResponse> retrieveTopCedears(Currency currency) {
        log.debug("Retrieving top cedears by {} balance", currency);

        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return Collections.emptyList();
        }

        var prices = fetchCedearPrices(cedears);
        var distribution = calculateBalanceDistribution(cedears, prices, currency, CedearEntity::getTicker);

        if (distribution.shares().isEmpty()) {
            return Collections.emptyList();
        }

        var result = new ArrayList<TopCedearResponse>();

        distribution.shares().stream()
                .limit(TOP_CEDEARS_LIMIT)
                .forEach(share -> result.add(new TopCedearResponse(
                        share.name(),
                        share.balance().setScale(2, RoundingMode.HALF_UP),
                        share.percentage()
                )));

        var othersEntries = distribution.shares().stream().skip(TOP_CEDEARS_LIMIT).toList();

        if (!othersEntries.isEmpty()) {
            var othersBalance = othersEntries.stream()
                    .map(BalanceShare::balance)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            result.add(new TopCedearResponse(
                    "Others",
                    othersBalance.setScale(2, RoundingMode.HALF_UP),
                    calculatePercentage(othersBalance, distribution.total())
            ));
        }

        return result;
    }

    @CacheResult(cacheName = INSIGHTS_BROKERS_CACHE)
    public List<BrokerBalanceResponse> retrieveBrokerBalanceDistribution(Currency currency) {
        log.debug("Retrieving broker balance distribution by {}", currency);

        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return Collections.emptyList();
        }

        var prices = fetchCedearPrices(cedears);
        var distribution = calculateBalanceDistribution(
                cedears,
                prices,
                currency,
                cedear -> cedear.getBroker().getName()
        );

        if (distribution.shares().isEmpty()) {
            return Collections.emptyList();
        }

        return distribution.shares().stream()
                .map(share -> new BrokerBalanceResponse(
                        share.name(),
                        share.balance().setScale(2, RoundingMode.HALF_UP),
                        share.percentage()
                ))
                .toList();
    }

    private BalanceDistribution calculateBalanceDistribution(
            List<CedearEntity> cedears,
            Map<String, CedearPriceResponse> prices,
            Currency currency,
            Function<CedearEntity, String> groupBy
    ) {
        var balances = new LinkedHashMap<String, BigDecimal>();
        var total = BigDecimal.ZERO;

        for (var cedear : cedears) {
            var priceValue = resolveCedearPrice(prices.get(cedear.getTicker()), currency, cedear.getTicker());
            var balance = priceValue.multiply(BigDecimal.valueOf(cedear.getQuantity()));
            balances.merge(groupBy.apply(cedear), balance, BigDecimal::add);
            total = total.add(balance);
        }

        if (total.compareTo(BigDecimal.ZERO) == 0) {
            return new BalanceDistribution(Collections.emptyList(), total);
        }

        var finalTotal = total;
        var shares = balances.entrySet()
                .stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .map(entry -> new BalanceShare(
                        entry.getKey(),
                        entry.getValue(),
                        calculatePercentage(entry.getValue(), finalTotal)
                ))
                .toList();

        return new BalanceDistribution(shares, total);
    }

    private BigDecimal calculatePercentage(BigDecimal balance, BigDecimal total) {
        return balance
                .multiply(BigDecimal.valueOf(100))
                .divide(total, 2, RoundingMode.HALF_UP);
    }

    @CacheResult(cacheName = INSIGHTS_HISTORICAL_BALANCE_CACHE)
    public Optional<HistoricalBalanceResponse> retrieveHistoricalBalances(DateRange dateRange) {
        log.debug("Retrieving historical balances for range {}", dateRange);

        LocalDate from;
        LocalDate to;

        if (dateRange == DateRange.ALL) {
            var earliest = dateBalanceService.findEarliestDate();
            var latest = dateBalanceService.findLatestDate();

            if (earliest.isEmpty() || latest.isEmpty() || earliest.get().isEqual(latest.get())) {
                log.debug("Not enough data for ALL range. Skipping results");
                return Optional.empty();
            }

            from = earliest.get();
            to = latest.get();
        } else {
            to = LocalDate.now(clock);
            from = to.minusDays(dateRange.days);
        }

        var sampleDates = generateSampleDates(from, to, dateRange.targetPoints);
        var records = dateBalanceService.findByDates(sampleDates);

        if (records.size() < 2) {
            log.debug("Less than 2 records found for range {}. Skipping results", dateRange);
            return Optional.empty();
        }

        var oldest = records.getFirst();
        var newest = records.getLast();

        var oldestArs = oldest.getBalance();
        var oldestUsd = oldest.getUsdBalance();
        var newestArs = newest.getBalance();
        var newestUsd = newest.getUsdBalance();

        var arsChange = calculateChange(newestArs, oldestArs).doubleValue();
        var usdChange = calculateChange(newestUsd, oldestUsd).doubleValue();
        var arsDiff = newestArs.subtract(oldestArs).setScale(2, RoundingMode.HALF_UP);
        var usdDiff = newestUsd.subtract(oldestUsd).setScale(2, RoundingMode.HALF_UP);

        var entries = records.stream()
                .map(dateBalanceEntity -> new HistoricalBalanceResponse.DateBalanceEntry(
                        dateBalanceEntity.getDate().format(DateTimeFormatter.ISO_LOCAL_DATE),
                        new Balance(
                                dateBalanceEntity.getBalance().setScale(2, RoundingMode.HALF_UP),
                                dateBalanceEntity.getUsdBalance().setScale(2, RoundingMode.HALF_UP)
                        )
                ))
                .toList();

        return Optional.of(new HistoricalBalanceResponse(
                entries,
                new HistoricalBalanceResponse.BalanceChange(arsChange, usdChange),
                new HistoricalBalanceResponse.PriceDifference(arsDiff, usdDiff)
        ));
    }

    public List<LocalDate> generateSampleDates(LocalDate from, LocalDate to, int points) {
        if (points <= 1) {
            return List.of(from);
        }

        long totalDays = ChronoUnit.DAYS.between(from, to);
        LinkedHashSet<LocalDate> dates = LinkedHashSet.newLinkedHashSet(points);

        for (int i = 0; i < points; i++) {
            long offset = Math.round((double) i * totalDays / (points - 1));
            dates.add(from.plusDays(offset));
        }

        return List.copyOf(dates);
    }

    private Map<String, CedearPriceResponse> fetchCedearPrices(List<CedearEntity> cedears) {
        var tickers = cedears.stream()
                .map(CedearEntity::getTicker)
                .collect(Collectors.toUnmodifiableSet());
        return cedearsServiceClient.retrieveCedearPrices(tickers);
    }

    private BigDecimal resolveCedearPrice(CedearPriceResponse price, Currency currency, String ticker) {
        if (price == null) {
            log.warn("No price found for ticker {}, defaulting to 0", ticker);
            return BigDecimal.ZERO;
        }

        var value = currency == Currency.ARS ? price.ars() : price.usd();
        if (value == null) {
            log.warn("Price missing for ticker {} in selected currency, defaulting to 0", ticker);
            return BigDecimal.ZERO;
        }

        return value;
    }

    private BigDecimal calculateChange(BigDecimal newVal, BigDecimal oldVal) {
        if (oldVal.compareTo(BigDecimal.ZERO) == 0) {
            return newVal.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : new BigDecimal("100.00");
        }

        return newVal.subtract(oldVal)
                .multiply(BigDecimal.valueOf(100))
                .divide(oldVal, 2, RoundingMode.HALF_UP);
    }
}
