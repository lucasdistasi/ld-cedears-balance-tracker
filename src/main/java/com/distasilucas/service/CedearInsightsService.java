package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.mapper.CedearInsightsMapper;
import com.distasilucas.model.Currency;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearCurrentPriceRequest;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.external.HistoricalCedearSummaryResponse;
import com.distasilucas.model.response.insights.CedearChangeResponse;
import com.distasilucas.model.response.insights.CedearDetailsResponse;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.service.external.CedearsServiceClient;
import com.distasilucas.service.external.TransactionServiceClient;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.distasilucas.constants.Constants.CEDEAR_NOT_FOUND;
import static com.distasilucas.constants.Constants.INSIGHTS_ALL_CEDEARS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_CEDEARS_CHANGE_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_CEDEAR_DETAILS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_TOP_GAINER_CACHE;
import static com.distasilucas.constants.Constants.TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE;

@Slf4j
@ApplicationScoped
public class CedearInsightsService {

    private final CedearService cedearService;
    private final CedearsServiceClient cedearsServiceClient;
    private final CedearInsightsMapper cedearInsightsMapper;
    private final TransactionServiceClient transactionServiceClient;
    private final PortfolioValuationService portfolioValuationService;

    @Inject
    public CedearInsightsService(
            CedearService cedearService,
            CedearsServiceClient cedearsServiceClient,
            CedearInsightsMapper cedearInsightsMapper,
            TransactionServiceClient transactionServiceClient,
            PortfolioValuationService portfolioValuationService
    ) {
        this.cedearService = cedearService;
        this.cedearsServiceClient = cedearsServiceClient;
        this.cedearInsightsMapper = cedearInsightsMapper;
        this.transactionServiceClient = transactionServiceClient;
        this.portfolioValuationService = portfolioValuationService;
    }

    @CacheResult(cacheName = INSIGHTS_ALL_CEDEARS_CACHE)
    public List<CedearsInsightsResponse> retrieveAllCedearsInsights(Currency currency) {
        log.debug("Retrieving all cedears insights by {}", currency);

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
        logTickerMapMismatch(ownedCedearsIds, cedearsMap.keySet());

        var historicalSummaries = retrieveHistoricalSummaries(ownedCedearsIds, cedearsMap);
        var totalBalance = portfolioValuationService.calculateTotalBalances(cedears, cedearsMap);
        var totalBalanceForCurrency = currency == Currency.ARS ? totalBalance.getKey() : totalBalance.getValue();

        return cedears.stream()
                .map(ownedCedear -> buildCedearsInsightsResponse(
                        ownedCedear,
                        cedearsMap,
                        historicalSummaries,
                        currency,
                        totalBalanceForCurrency
                ))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(
                        (CedearsInsightsResponse response) -> {
                            var balance = currency == Currency.ARS ? response.balance().ars() : response.balance().usd();
                            return balance != null ? new BigDecimal(balance) : BigDecimal.ZERO;
                        },
                        Comparator.reverseOrder()
                ))
                .toList();
    }

    @CacheResult(cacheName = INSIGHTS_CEDEARS_CHANGE_CACHE)
    public List<CedearChangeResponse> retrieveCedearsChange(Currency currency) {
        log.debug("Retrieving cedears 24h changes in {}", currency);

        var ownedTickers = cedearService.findAll()
                .stream()
                .map(CedearEntity::getTicker)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (ownedTickers.isEmpty()) {
            return Collections.emptyList();
        }

        var cedearsByTicker = cedearsServiceClient.findAllByTickers(ownedTickers)
                .stream()
                .collect(Collectors.toMap(CedearClientResponse::ticker, Function.identity(), (first, ignored) -> first));

        return ownedTickers.stream()
                .map(cedearsByTicker::get)
                .filter(Objects::nonNull)
                .map(cedear -> cedearInsightsMapper.toCedearChangeResponse(cedear, currency))
                .sorted(Comparator.comparingDouble(CedearChangeResponse::percentageChange24h).reversed())
                .toList();
    }

    @CacheResult(cacheName = INSIGHTS_TOP_GAINER_CACHE)
    public Optional<CedearTopGainerResponse> findTop24hGainer() {
        log.debug("Retrieving top 24h gainer for owned cedears");

        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return Optional.empty();
        }

        var tickers = cedears.stream()
                .map(CedearEntity::getTicker)
                .toList();

        return Optional.of(cedearsServiceClient.findTop24hGainer(tickers));
    }

    @CacheResult(cacheName = INSIGHTS_CEDEAR_DETAILS_CACHE)
    public CedearDetailsResponse retrieveCedearDetails(String ticker) {
        log.debug("Retrieving cedear details for ticker {}", ticker);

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

                    return cedearInsightsMapper.toBrokerHolding(cedear, arsBalance, usdBalance, percentage);
                })
                .toList();

        return cedearInsightsMapper.toCedearDetailsResponse(ticker, cedearInfo, totalArs, totalUsd, brokers);
    }

    private CedearsInsightsResponse buildCedearsInsightsResponse(
            CedearEntity ownedCedear,
            Map<String, CedearClientResponse> cedearsMap,
            Map<String, HistoricalCedearSummaryResponse> historicalSummaries,
            Currency currency,
            BigDecimal totalBalance
    ) {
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

        var cedearArsBalance = calculateBalance(ars, ownedCedear.getQuantity());
        var cedearUsdBalance = calculateBalance(usd, ownedCedear.getQuantity());
        var cedearBalanceForCurrency = currency == Currency.ARS ? cedearArsBalance : cedearUsdBalance;
        var percentage = calculatePercentage(cedearBalanceForCurrency, totalBalance);

        return cedearInsightsMapper.toCedearsInsightsResponse(
                ownedCedear,
                cedear,
                cedearArsBalance,
                cedearUsdBalance,
                percentage,
                historicalSummaries.get(ownedCedear.getTicker())
        );
    }

    private Map<String, HistoricalCedearSummaryResponse> retrieveHistoricalSummaries(
            Set<String> ownedCedearsIds,
            Map<String, CedearClientResponse> cedearsMap
    ) {
        var currentPricesByTicker = new HashMap<String, CedearCurrentPriceRequest>();

        ownedCedearsIds.stream()
                .filter(cedearsMap::containsKey)
                .forEach(ticker -> {
                    var price = cedearsMap.get(ticker).price();
                    currentPricesByTicker.put(ticker, new CedearCurrentPriceRequest(
                            price != null && price.ars() != null ? new BigDecimal(price.ars()) : null,
                            price != null && price.usd() != null ? new BigDecimal(price.usd()) : null
                    ));
                });

        if (currentPricesByTicker.isEmpty()) {
            return Collections.emptyMap();
        }

        try {
            var summaries = transactionServiceClient.retrieveHistoricalSummary(currentPricesByTicker);
            return summaries != null ? summaries : Collections.emptyMap();
        } catch (ApiException ex) {
            log.warn("{}; returning insights without historical summaries",
                    TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE, ex);
            return Collections.emptyMap();
        }
    }

    private void logTickerMapMismatch(Set<String> ownedCedearsIds, Set<String> cedearMapTickers) {
        var missingTickers = new HashSet<>(ownedCedearsIds);
        missingTickers.removeAll(cedearMapTickers);

        var unexpectedTickers = new HashSet<>(cedearMapTickers);
        unexpectedTickers.removeAll(ownedCedearsIds);

        if (!missingTickers.isEmpty() || !unexpectedTickers.isEmpty()) {
            log.warn(
                    "CEDEAR ticker mismatch: missing owned tickers from price response {}, unexpected tickers {}",
                    missingTickers,
                    unexpectedTickers
            );
        }
    }

    private BigDecimal calculateBalance(String price, Long quantity) {
        if (price == null) {
            return null;
        }

        return new BigDecimal(price)
                .multiply(new BigDecimal(quantity))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private double calculatePercentage(BigDecimal cedearBalance, BigDecimal totalBalance) {
        if (cedearBalance == null || totalBalance == null || totalBalance.compareTo(BigDecimal.ZERO) == 0) {
            return 0.0;
        }

        return cedearBalance
                .multiply(new BigDecimal("100"))
                .divide(totalBalance, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
