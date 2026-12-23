package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.LastDayChange;
import com.distasilucas.model.external.Price;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PortfolioValuationServiceTest {

    private PortfolioValuationService portfolioValuationService;

    @BeforeEach
    void setUp() {
        portfolioValuationService = new PortfolioValuationService();
    }

    @Test
    void shouldReturnCorrectTotalsWhenSingleCedear() {
        // SPY: qty=20, ars=50000, usd=33 → ars=1000000.00, usd=660.00
        var cedears = List.of(TestUtils.cedearEntity());
        var cedearsMap = Map.of("SPY", TestUtils.cedear());

        var result = portfolioValuationService.calculateTotalBalances(cedears, cedearsMap);

        assertEquals(new BigDecimal("1000000.00"), result.getKey());
        assertEquals(new BigDecimal("660.00"), result.getValue());
    }

    @Test
    void shouldReturnSummedTotalsWhenMultipleCedears() {
        // SPY: qty=20, ars=50000, usd=33  → ars=1000000, usd=660
        // AAPL: qty=5,  ars=20000, usd=14 → ars=100000,  usd=70
        // Total: ars=1100000.00, usd=730.00
        var aaplEntity = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var aaplCedear = new CedearClientResponse(
                "AAPL",
                "Apple Inc.",
                new Price(new BigDecimal("20000"), new BigDecimal("14")),
                new LastDayChange(BigDecimal.ZERO, BigDecimal.ZERO),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
        );

        var result = portfolioValuationService.calculateTotalBalances(
                List.of(TestUtils.cedearEntity(), aaplEntity),
                Map.of("SPY", TestUtils.cedear(), "AAPL", aaplCedear)
        );

        assertEquals(new BigDecimal("1100000.00"), result.getKey());
        assertEquals(new BigDecimal("730.00"), result.getValue());
    }

    @Test
    void shouldDefaultMissingPriceDataToZero() {
        var aaplEntity = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var aaplCedear = new CedearClientResponse("AAPL", "Apple Inc.", null, null, null, null, null);

        var result = portfolioValuationService.calculateTotalBalances(
                List.of(TestUtils.cedearEntity(), aaplEntity),
                Map.of("AAPL", aaplCedear)
        );

        assertEquals(new BigDecimal("0.00"), result.getKey());
        assertEquals(new BigDecimal("0.00"), result.getValue());
    }

    @Test
    void shouldDefaultMissingCurrencyPricesToZero() {
        var aaplEntity = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var spyCedear = new CedearClientResponse("SPY", "SPDR S&P 500 ETF Trust", new Price(null, new BigDecimal("3")), null, null, null, null);
        var aaplCedear = new CedearClientResponse("AAPL", "Apple Inc.", new Price(new BigDecimal("7"), null), null, null, null, null);

        var result = portfolioValuationService.calculateTotalBalances(
                List.of(TestUtils.cedearEntity(), aaplEntity),
                Map.of("SPY", spyCedear, "AAPL", aaplCedear)
        );

        assertEquals(new BigDecimal("35.00"), result.getKey());
        assertEquals(new BigDecimal("60.00"), result.getValue());
    }
}
