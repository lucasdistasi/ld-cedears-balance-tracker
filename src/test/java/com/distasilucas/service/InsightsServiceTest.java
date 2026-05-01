package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.external.LastDayChange;
import com.distasilucas.model.external.Price;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.TotalBalanceResponse;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.LastDayMoneyChange;
import com.distasilucas.model.response.insights.LastDayPercentageChange;
import com.distasilucas.service.external.CedearsServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsightsServiceTest {

    @Mock
    private CedearService cedearService;

    @Mock
    private CedearsServiceClient cedearsClient;

    @Mock
    private DateBalanceService dateBalanceService;

    private final Clock clock = Clock.fixed(Instant.parse("2026-04-25T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate YESTERDAY = LocalDate.of(2026, 4, 24);

    private InsightsService insightsService;

    @BeforeEach
    void setUp() {
        insightsService = new InsightsService(cedearService, cedearsClient, dateBalanceService, clock);
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedears() {
        when(cedearService.findAll()).thenReturn(Collections.emptyList());

        List<CedearsInsightsResponse> result = insightsService.retrieveAllCedearsInsights();

        assertTrue(result.isEmpty());
        verify(cedearService).findAll();
        verifyNoInteractions(cedearsClient);
    }

    @Test
    void shouldReturnSingleInsightsResponseWithCorrectValuesWhenOneCedear() {
        var cedearEntity = TestUtils.cedearEntity();
        var cedear = TestUtils.cedear();
        var expected = new CedearsInsightsResponse(
                "SPY",
                20L,
                100,
                new Balance("1000000.00", "660.00"),
                new CurrentPrice("50000", "33"),
                new LastDayPercentageChange(1.25, 0.75),
                20L
        );

        when(cedearService.findAll()).thenReturn(List.of(cedearEntity));
        when(cedearsClient.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(cedear));

        var result = insightsService.retrieveAllCedearsInsights();

        assertEquals(List.of(expected), result);
        verify(cedearService).findAll();
        verify(cedearsClient).findAllByTickers(Set.of("SPY"));
    }

    @Test
    void shouldReturnCorrectTotalsWhenSingleCedear() {
        // SPY: qty=20, ars=50000, usd=33 → ars=1000000.00, usd=660.00
        var cedears = List.of(TestUtils.cedearEntity());
        var cedearsMap = Map.of("SPY", TestUtils.cedear());

        var result = insightsService.calculateTotalBalances(cedears, cedearsMap);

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
                new Price("20000", "14"),
                new LastDayChange(BigDecimal.ZERO, BigDecimal.ZERO),
                20L,
                "RAVA",
                LocalDateTime.of(2025, 10, 14, 16, 0)
        );

        var result = insightsService.calculateTotalBalances(
                List.of(TestUtils.cedearEntity(), aaplEntity),
                Map.of("SPY", TestUtils.cedear(), "AAPL", aaplCedear)
        );

        assertEquals(new BigDecimal("1100000.00"), result.getKey());
        assertEquals(new BigDecimal("730.00"), result.getValue());
    }

    @Test
    void shouldReturnZeroBalanceWhenNoOwnedCedears() {
        when(cedearService.findAll()).thenReturn(Collections.emptyList());

        var result = insightsService.retrieveBalanceSummary();

        assertEquals(BalanceSummaryResponse.zero(), result);
        verify(cedearService).findAll();
        verifyNoInteractions(cedearsClient, dateBalanceService);
    }

    @Test
    void shouldReturnHundredPercentLastDayChangeWhenNoPreviousDayBalance() {
        // prevArs=0, prevUsd=0 → today>0 → lastDayChange = 100.0 for both
        // moneyChange: 1000000.00 - 0 = 1000000.00 / 660.00 - 0 = 660.00
        when(cedearService.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClient.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));
        when(dateBalanceService.findByDate(YESTERDAY)).thenReturn(Optional.empty());

        var expected = new BalanceSummaryResponse(
                new TotalBalanceResponse(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                new LastDayPercentageChange(100.0, 100.0),
                new LastDayMoneyChange(new BigDecimal("1000000.00"), new BigDecimal("660.00"))
        );

        assertEquals(expected, insightsService.retrieveBalanceSummary());
    }

    @Test
    void shouldReturnCalculatedLastDayChangeWhenPreviousDayBalanceExists() {
        // prevArs=800000, prevUsd=550
        // ars change = (1000000 - 800000) * 100 / 800000 = 25.00
        // usd change = (660    - 550)    * 100 / 550    = 20.00
        // moneyChange: ars = 200000.00, usd = 110.00
        var prevBalance = new DateBalanceEntity(
                UUID.randomUUID(), new BigDecimal("800000"), new BigDecimal("550"), YESTERDAY
        );

        when(cedearService.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClient.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));
        when(dateBalanceService.findByDate(YESTERDAY)).thenReturn(Optional.of(prevBalance));

        var expected = new BalanceSummaryResponse(
                new TotalBalanceResponse(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                new LastDayPercentageChange(25.0, 20.0),
                new LastDayMoneyChange(new BigDecimal("200000.00"), new BigDecimal("110.00"))
        );

        assertEquals(expected, insightsService.retrieveBalanceSummary());
    }

    @Test
    void shouldSkipTickerWhenPriceIsNull() {
        // SPY is in the portfolio but returned prices map has a different ticker → SPY skipped
        // totals = 0.00 / 0.00, lastDayChange = 0.0 / 0.0
        when(cedearService.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClient.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("OTHER", new CedearPriceResponse(new BigDecimal("100"), new BigDecimal("1"))));
        when(dateBalanceService.findByDate(YESTERDAY)).thenReturn(Optional.empty());

        var expected = new BalanceSummaryResponse(
                new TotalBalanceResponse(new BigDecimal("0.00"), new BigDecimal("0.00")),
                new LastDayPercentageChange(0.0, 0.0),
                new LastDayMoneyChange(new BigDecimal("0.00"), new BigDecimal("0.00"))
        );

        assertEquals(expected, insightsService.retrieveBalanceSummary());
    }

    @Test
    void shouldReturnEmptyWhenNoOwnedCedearsForTopGainer() {
        when(cedearService.findAll()).thenReturn(Collections.emptyList());

        var result = insightsService.findTop24hGainer();

        assertTrue(result.isEmpty());
        verify(cedearService).findAll();
        verifyNoInteractions(cedearsClient, dateBalanceService);
    }

    @Test
    void shouldReturnTopGainerForOwnedCedears() {
        var arsGainer = new CedearSummaryResponse("SPY", new BigDecimal("50000"), new BigDecimal("1.25"));
        var usdGainer = new CedearSummaryResponse("AAPL", new BigDecimal("33"), new BigDecimal("0.75"));
        var topGainer = new CedearTopGainerResponse(arsGainer, usdGainer);

        when(cedearService.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClient.findTop24hGainer(List.of("SPY"))).thenReturn(topGainer);

        var result = insightsService.findTop24hGainer();

        assertFalse(result.isEmpty());
        assertEquals(topGainer, result.get());
        verify(cedearService).findAll();
        verify(cedearsClient).findTop24hGainer(List.of("SPY"));
    }
}