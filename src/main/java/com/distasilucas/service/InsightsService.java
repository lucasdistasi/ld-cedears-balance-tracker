package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.Currency;
import com.distasilucas.model.DateRange;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.TotalBalanceResponse;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerHolding;
import com.distasilucas.model.response.insights.CedearDetailsResponse;
import com.distasilucas.model.response.insights.CedearInfo;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.HistoricalBalanceResponse;
import com.distasilucas.model.response.insights.LastDayMoneyChange;
import com.distasilucas.model.response.insights.LastDayPercentageChange;
import com.distasilucas.model.response.insights.BrokerBalanceResponse;
import com.distasilucas.model.response.insights.TopCedearResponse;
import com.distasilucas.service.external.CedearsServiceClient;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;

import static com.distasilucas.constants.Constants.CEDEAR_NOT_FOUND;
import static com.distasilucas.constants.Constants.INSIGHTS_ALL_CEDEARS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_BALANCE_SUMMARY_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_CEDEAR_DETAILS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_HISTORICAL_BALANCE_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_TOP_CEDEARS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_TOP_GAINER_CACHE;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    private static final int TOP_CEDEARS_LIMIT = 10;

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

    @CacheResult(cacheName = INSIGHTS_ALL_CEDEARS_CACHE)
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

                    if (cedear == null) {
                        log.warn("No response data found for ticker {}, skipping", ownedCedear.getTicker());
                        return null;
                    }

                    var price = cedear.price();
                    var ars = price != null ? price.ars() : null;
                    var usd = price != null ? price.usd() : null;

                    if (ars == null) {
                        log.warn("ARS price missing for ticker {}", ownedCedear.getTicker());
                    }

                    if (usd == null) {
                        log.warn("USD price missing for ticker {}", ownedCedear.getTicker());
                    }

                    var lastDayChange = cedear.lastDayChange();
                    var lastDayChangeArs = lastDayChange != null ? lastDayChange.ars() : null;
                    var lastDayChangeUsd = lastDayChange != null ? lastDayChange.usd() : null;

                    var cedearArsBalance = calculateBalance(ars, ownedCedear.getQuantity());
                    var cedearUsdBalance = calculateBalance(usd, ownedCedear.getQuantity());
                    var percentage = calculatePercentage(cedearUsdBalance, totalBalance.getValue());

                    return new CedearsInsightsResponse(
                            ownedCedear.getTicker(),
                            ownedCedear.getQuantity(),
                            percentage,
                            new Balance(cedearArsBalance, cedearUsdBalance),
                            new CurrentPrice(ars, usd),
                            new LastDayPercentageChange(lastDayChangeArs, lastDayChangeUsd),
                            cedear.ratio() != null ? cedear.ratio() : 0L
                    );
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(
                        (CedearsInsightsResponse response) -> {
                            var usdBalance = response.balance().usd();
                            return usdBalance != null ? new BigDecimal(usdBalance) : BigDecimal.ZERO;
                        },
                        Comparator.reverseOrder()
                ))
                .toList();
    }

    public Map.Entry<BigDecimal, BigDecimal> calculateTotalBalances(List<CedearEntity> userCedears, Map<String, CedearClientResponse> cedearsMap) {
        var arsTotalBalance = BigDecimal.ZERO;
        var usdTotalBalance = BigDecimal.ZERO;

        for (var cedear : userCedears) {
            var cedearPrice = cedearsMap.get(cedear.getTicker());
            var arsPrice = "0";
            var usdPrice = "0";

            if (cedearPrice != null && cedearPrice.price() != null) {
                arsPrice = cedearPrice.price().ars();
                usdPrice = cedearPrice.price().usd();

                if (arsPrice == null) {
                    log.warn("ARS price missing for ticker {}, defaulting to 0", cedear.getTicker());
                    arsPrice = "0";
                }

                if (usdPrice == null) {
                    log.warn("USD price missing for ticker {}, defaulting to 0", cedear.getTicker());
                    usdPrice = "0";
                }
            } else {
                log.warn("No price data found for ticker {}, defaulting to 0", cedear.getTicker());
            }

            arsTotalBalance = arsTotalBalance.add(
                    new BigDecimal(arsPrice).multiply(BigDecimal.valueOf(cedear.getQuantity())));
            usdTotalBalance = usdTotalBalance.add(
                    new BigDecimal(usdPrice).multiply(BigDecimal.valueOf(cedear.getQuantity())));
        }

        arsTotalBalance = arsTotalBalance.setScale(2, RoundingMode.HALF_UP);
        usdTotalBalance = usdTotalBalance.setScale(2, RoundingMode.HALF_UP);

        return new AbstractMap.SimpleImmutableEntry<>(arsTotalBalance, usdTotalBalance);
    }

    @CacheResult(cacheName = INSIGHTS_BALANCE_SUMMARY_CACHE)
    public BalanceSummaryResponse retrieveBalanceSummary() {
        log.info("Retrieving balance summary");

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
            BigDecimal ars;
            BigDecimal usd;

            if (price == null) {
                log.warn("No price found for ticker {}, defaulting to 0", cedear.getTicker());
                ars = BigDecimal.ZERO;
                usd = BigDecimal.ZERO;
            } else {
                if (price.ars() == null) {
                    log.warn("ARS price missing for ticker {}, defaulting to 0", cedear.getTicker());
                    ars = BigDecimal.ZERO;
                } else {
                    ars = price.ars();
                }

                if (price.usd() == null) {
                    log.warn("USD price missing for ticker {}, defaulting to 0", cedear.getTicker());
                    usd = BigDecimal.ZERO;
                } else {
                    usd = price.usd();
                }
            }

            accArs = accArs.add(ars.multiply(BigDecimal.valueOf(cedear.getQuantity())));
            accUsd = accUsd.add(usd.multiply(BigDecimal.valueOf(cedear.getQuantity())));
        }

        var totalArs = accArs.setScale(2, RoundingMode.HALF_UP);
        var totalUsd = accUsd.setScale(2, RoundingMode.HALF_UP);

        var yesterday = LocalDate.now(clock).minusDays(1);
        var prevBalance = dateBalanceService.findByDate(yesterday);
        var prevArs = prevBalance.map(DateBalanceEntity::getBalance).orElse(BigDecimal.ZERO);
        var prevUsd = prevBalance.map(DateBalanceEntity::getUsdBalance).orElse(BigDecimal.ZERO);
        var lastDayChange = new LastDayPercentageChange(
                calculateChange(totalArs, prevArs),
                calculateChange(totalUsd, prevUsd)
        );
        var lastDayMoneyChange = new LastDayMoneyChange(
                totalArs.subtract(prevArs).setScale(2, RoundingMode.HALF_UP),
                totalUsd.subtract(prevUsd).setScale(2, RoundingMode.HALF_UP)
        );
        var totalBalanceResponse = new TotalBalanceResponse(totalArs, totalUsd);

        return new BalanceSummaryResponse(totalBalanceResponse, lastDayChange, lastDayMoneyChange);
    }

    @CacheResult(cacheName = INSIGHTS_TOP_GAINER_CACHE)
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

    @CacheResult(cacheName = INSIGHTS_TOP_CEDEARS_CACHE)
    public List<TopCedearResponse> retrieveTopCedears(Currency currency) {
        log.info("Retrieving top cedears by {} balance", currency);

        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return Collections.emptyList();
        }

        var tickers = cedears.stream()
                .map(CedearEntity::getTicker)
                .collect(Collectors.toUnmodifiableSet());
        var prices = cedearsServiceClient.retrieveCedearPrices(tickers);

        var balances = new LinkedHashMap<String, BigDecimal>();
        var total = BigDecimal.ZERO;

        for (var cedear : cedears) {
            var price = prices.get(cedear.getTicker());
            BigDecimal priceValue;

            if (price == null) {
                log.warn("No price found for ticker {}, defaulting to 0", cedear.getTicker());
                priceValue = BigDecimal.ZERO;
            } else {
                priceValue = currency == Currency.ARS ? price.ars() : price.usd();

                if (priceValue == null) {
                    log.warn("Price missing for ticker {} in selected currency, defaulting to 0", cedear.getTicker());
                    priceValue = BigDecimal.ZERO;
                }
            }

            var balance = priceValue
                    .multiply(BigDecimal.valueOf(cedear.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            balances.put(cedear.getTicker(), balance);
            total = total.add(balance);
        }

        if (total.compareTo(BigDecimal.ZERO) == 0) {
            return Collections.emptyList();
        }

        var sorted = balances.entrySet()
                .stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .toList();

        var finalTotal = total;
        var result = new ArrayList<TopCedearResponse>();

        sorted.stream()
                .limit(TOP_CEDEARS_LIMIT)
                .forEach(entry -> {
                    var percentage = entry.getValue()
                            .multiply(BigDecimal.valueOf(100))
                            .divide(finalTotal, 2, RoundingMode.HALF_UP);
                    result.add(new TopCedearResponse(entry.getKey(), entry.getValue(), percentage));
                });

        var othersEntries = sorted.stream().skip(TOP_CEDEARS_LIMIT).toList();

        if (!othersEntries.isEmpty()) {
            var othersBalance = othersEntries.stream()
                    .map(Map.Entry::getValue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            var othersPercentage = othersBalance
                    .multiply(BigDecimal.valueOf(100))
                    .divide(finalTotal, 2, RoundingMode.HALF_UP);
            result.add(new TopCedearResponse("Others", othersBalance, othersPercentage));
        }

        return result;
    }

    @CacheResult(cacheName = INSIGHTS_BROKERS_CACHE)
    public List<BrokerBalanceResponse> retrieveBrokerBalanceDistribution(Currency currency) {
        log.info("Retrieving broker balance distribution by {}", currency);

        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return Collections.emptyList();
        }

        var tickers = cedears.stream()
                .map(CedearEntity::getTicker)
                .collect(Collectors.toUnmodifiableSet());
        var prices = cedearsServiceClient.retrieveCedearPrices(tickers);

        var balances = new LinkedHashMap<String, BigDecimal>();
        var total = BigDecimal.ZERO;

        for (var cedear : cedears) {
            var price = prices.get(cedear.getTicker());
            BigDecimal priceValue;

            if (price == null) {
                log.warn("No price found for ticker {}, defaulting to 0", cedear.getTicker());
                priceValue = BigDecimal.ZERO;
            } else {
                priceValue = currency == Currency.ARS ? price.ars() : price.usd();

                if (priceValue == null) {
                    log.warn("Price missing for ticker {} in selected currency, defaulting to 0", cedear.getTicker());
                    priceValue = BigDecimal.ZERO;
                }
            }

            var balance = priceValue
                    .multiply(BigDecimal.valueOf(cedear.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            balances.merge(cedear.getBroker().getName(), balance, BigDecimal::add);
            total = total.add(balance);
        }

        if (total.compareTo(BigDecimal.ZERO) == 0) {
            return Collections.emptyList();
        }

        var finalTotal = total;
        return balances.entrySet()
                .stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .map(entry -> {
                    var percentage = entry.getValue()
                            .multiply(BigDecimal.valueOf(100))
                            .divide(finalTotal, 2, RoundingMode.HALF_UP);
                    return new BrokerBalanceResponse(entry.getKey(), entry.getValue(), percentage);
                })
                .toList();
    }

    @CacheResult(cacheName = INSIGHTS_CEDEAR_DETAILS_CACHE)
    public CedearDetailsResponse retrieveCedearDetails(String ticker) {
        log.info("Retrieving cedear details for ticker {}", ticker);

        var cedears = cedearService.findAllByTicker(ticker);

        if (cedears.isEmpty()) {
            String message = String.format(CEDEAR_NOT_FOUND, ticker);
            throw new ApiException(message, Response.Status.NOT_FOUND);
        }

        var cedearInfo = cedearsServiceClient.findByTicker(ticker);
        var price = cedearInfo.price();
        var priceArs = price != null ? price.ars() : null;
        var priceUsd = price != null ? price.usd() : null;

        if (priceArs == null) {
            log.warn("ARS price missing for ticker {}", ticker);
        }

        if (priceUsd == null) {
            log.warn("USD price missing for ticker {}", ticker);
        }

        var priceArsForCalc = priceArs != null ? priceArs : "0";
        var priceUsdForCalc = priceUsd != null ? priceUsd : "0";

        var lastDayChange = cedearInfo.lastDayChange();
        var lastDayChangeArs = lastDayChange != null ? lastDayChange.ars() : null;
        var lastDayChangeUsd = lastDayChange != null ? lastDayChange.usd() : null;

        var totalQuantity = cedears.stream().mapToLong(CedearEntity::getQuantity).sum();
        var totalArs = BigDecimal.ZERO;
        var totalUsd = BigDecimal.ZERO;

        for (var cedear : cedears) {
            totalArs = totalArs.add(new BigDecimal(priceArsForCalc).multiply(BigDecimal.valueOf(cedear.getQuantity())));
            totalUsd = totalUsd.add(new BigDecimal(priceUsdForCalc).multiply(BigDecimal.valueOf(cedear.getQuantity())));
        }

        totalArs = totalArs.setScale(2, RoundingMode.HALF_UP);
        totalUsd = totalUsd.setScale(2, RoundingMode.HALF_UP);

        var brokers = cedears.stream()
                .map(cedear -> {
                    var arsBalance = new BigDecimal(priceArsForCalc)
                            .multiply(BigDecimal.valueOf(cedear.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    var usdBalance = new BigDecimal(priceUsdForCalc)
                            .multiply(BigDecimal.valueOf(cedear.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    var percentage = BigDecimal.valueOf(cedear.getQuantity())
                            .multiply(BigDecimal.valueOf(100))
                            .divide(BigDecimal.valueOf(totalQuantity), 2, RoundingMode.HALF_UP)
                            .doubleValue();

                    return new BrokerHolding(
                            cedear.getBroker().getName(),
                            cedear.getQuantity(),
                            new Balance(arsBalance, usdBalance),
                            percentage
                    );
                })
                .toList();

        var cedearDetails = new CedearInfo(
                ticker,
                new CurrentPrice(priceArs, priceUsd),
                new LastDayPercentageChange(lastDayChangeArs, lastDayChangeUsd)
        );

        return new CedearDetailsResponse(cedearDetails, new Balance(totalArs, totalUsd), brokers);
    }

    @CacheResult(cacheName = INSIGHTS_HISTORICAL_BALANCE_CACHE)
    public Optional<HistoricalBalanceResponse> retrieveHistoricalBalances(DateRange dateRange) {
        log.info("Retrieving historical balances for range {}", dateRange);

        LocalDate from;
        LocalDate to;

        if (dateRange == DateRange.ALL) {
            var earliest = dateBalanceService.findEarliestDate();
            var latest = dateBalanceService.findLatestDate();

            if (earliest.isEmpty() || latest.isEmpty() || earliest.get().isEqual(latest.get())) {
                log.info("Not enough data for ALL range. Skipping results");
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
            log.info("Less than 2 records found for range {}. Skipping results", dateRange);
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

    private BigDecimal calculateBalance(String price, Long quantity) {
        if (price == null) {
            return null;
        }

        return new BigDecimal(price)
                .multiply(new BigDecimal(quantity))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private double calculatePercentage(BigDecimal cedearUSDBalance, BigDecimal totalUSDBalance) {
        if (cedearUSDBalance == null || totalUSDBalance == null || totalUSDBalance.compareTo(BigDecimal.ZERO) == 0) {
            return 0.0;
        }

        return cedearUSDBalance
                .multiply(new BigDecimal("100"))
                .divide(totalUSDBalance, 2, RoundingMode.HALF_UP)
                .doubleValue();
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
