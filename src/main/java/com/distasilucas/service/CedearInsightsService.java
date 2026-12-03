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
    public List<CedearsInsightsResponse> retrieveAllCedearsInsights() {
        log.debug("Retrieving all cedears insights");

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

        return cedears.stream()
                .map(ownedCedear -> buildCedearsInsightsResponse(
                        ownedCedear,
                        cedearsMap,
                        historicalSummaries,
                        totalBalance.getKey(),
                        totalBalance.getValue()
                ))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(CedearsInsightsResponse::ticker))
                .toList();
    }

    @CacheResult(cacheName = INSIGHTS_CEDEARS_CHANGE_CACHE)
    public List<CedearChangeResponse> retrieveCedearsChange(Currency currency) {
        log.debug("Retrieving cedear 24h changes ordered by {}", currency);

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
                .map(cedearInsightsMapper::toCedearChangeResponse)
                .sorted(Comparator
                        .comparingDouble((CedearChangeResponse change) -> percentageChange(change, currency))
                        .reversed()
                        .thenComparing(CedearChangeResponse::id))
                .toList();
    }

    private double percentageChange(CedearChangeResponse change, Currency currency) {
        return switch (currency) {
            case ARS -> change.percentageChange24h().ars();
            case USD -> change.percentageChange24h().usd();
        };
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
            BigDecimal totalArsBalance,
            BigDecimal totalUsdBalance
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
        var arsPercentage = calculatePercentage(cedearArsBalance, totalArsBalance);
        var usdPercentage = calculatePercentage(cedearUsdBalance, totalUsdBalance);

        return cedearInsightsMapper.toCedearsInsightsResponse(
                ownedCedear,
                cedear,
                cedearArsBalance,
                cedearUsdBalance,
                arsPercentage,
                usdPercentage,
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
