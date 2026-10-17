package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.Currency;
import com.distasilucas.model.DateRange;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.external.LastDayChange;
import com.distasilucas.model.external.Price;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerHolding;
import com.distasilucas.model.response.insights.CedearChangeResponse;
import com.distasilucas.model.response.insights.CedearInfo;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.NetChange;
import com.distasilucas.model.response.insights.PercentageChange;
import com.distasilucas.model.response.insights.TopCedearResponse;
import com.distasilucas.service.external.CedearsServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsightsServiceTest {

    @Mock
    private CedearService cedearServiceMock;

    @Mock
    private CedearsServiceClient cedearsClientMock;

    @Mock
    private DateBalanceService dateBalanceServiceMock;

    private final Clock clock = Clock.fixed(Instant.parse("2026-04-25T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate YESTERDAY = LocalDate.of(2026, Month.APRIL, 24);

    private InsightsService insightsService;

    @BeforeEach
    void setUp() {
        insightsService = new InsightsService(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock, clock);
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedears() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        List<CedearsInsightsResponse> result = insightsService.retrieveAllCedearsInsights(Currency.ARS);

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock);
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
                new PercentageChange(1.25, 0.75),
                20L
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(cedearEntity));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(cedear));

        var result = insightsService.retrieveAllCedearsInsights(Currency.ARS);

        assertEquals(List.of(expected), result);
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).findAllByTickers(Set.of("SPY"));
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedearsForChanges() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = insightsService.retrieveCedearsChange(Currency.USD);

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock);
    }

    @Test
    void shouldReturnDistinctCedearChangesOrderedByUsdPercentage() {
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "SPY", 10L, iol);
        var aaplBalanz = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, balanz);
        var aaplResponse = new CedearClientResponse(
                "AAPL",
                new Price("20000", "14.00"),
                new LastDayChange(new BigDecimal("2.50"), new BigDecimal("3.25")),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol, aaplBalanz));
        when(cedearsClientMock.findAllByTickers(anyCollection())).thenReturn(List.of(TestUtils.cedear(), aaplResponse));

        var result = insightsService.retrieveCedearsChange(Currency.USD);

        assertEquals(2, result.size());
        assertEquals("AAPL", result.getFirst().id());
        assertEquals(3.25, result.getFirst().percentageChange24h());
        assertEquals("14.00", result.getFirst().currentPrice());
        assertEquals("SPY", result.get(1).id());
        assertEquals(0.75, result.get(1).percentageChange24h());
        assertEquals("33", result.get(1).currentPrice());
        verify(cedearsClientMock).findAllByTickers(Set.of("SPY", "AAPL"));
    }

    @Test
    void shouldUseArsPriceAndPercentageForCedearChanges() {
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(TestUtils.cedear()));

        var result = insightsService.retrieveCedearsChange(Currency.ARS);

        assertEquals(List.of(new CedearChangeResponse("SPY", 1.25, "50000")), result);
        verify(cedearsClientMock).findAllByTickers(Set.of("SPY"));
    }

    @Test
    void shouldSkipOwnedTickerMissingFromCedearsServiceChanges() {
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(Collections.emptyList());

        var result = insightsService.retrieveCedearsChange(Currency.USD);

        assertTrue(result.isEmpty());
        verify(cedearsClientMock).findAllByTickers(Set.of("SPY"));
    }

    @Test
    void shouldSortAndCalculatePercentageByUsdWhenCurrencyIsUSD() {
        // SPY: qty=20, usd=33 → usdBalance=660.00 (90.41%)
        // AAPL: qty=5, usd=14 → usdBalance=70.00 (9.59%)
        // Total: 730.00
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var aaplResponse = new CedearClientResponse(
                "AAPL",
                new Price("20000", "14"),
                new LastDayChange(BigDecimal.ZERO, BigDecimal.ZERO),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.findAllByTickers(anyCollection())).thenReturn(List.of(TestUtils.cedear(), aaplResponse));

        var result = insightsService.retrieveAllCedearsInsights(Currency.USD);

        assertEquals(2, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals("AAPL", result.get(1).ticker());
        assertEquals(90.41, result.getFirst().percentage());
        assertEquals(9.59, result.get(1).percentage());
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
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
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
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = insightsService.retrieveBalanceSummary();

        assertEquals(BalanceSummaryResponse.zero(), result);
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock, dateBalanceServiceMock);
    }

    @Test
    void shouldReturnHundredPercentLastDayChangeWhenNoPreviousDayBalance() {
        // prevArs=0, prevUsd=0 → today>0 → lastDayChange = 100.0 for both
        // moneyChange: 1000000.00 - 0 = 1000000.00 / 660.00 - 0 = 660.00
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));
        when(dateBalanceServiceMock.findByDate(YESTERDAY)).thenReturn(Optional.empty());

        var expected = new BalanceSummaryResponse(
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                new NetChange(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                new PercentageChange(100.0, 100.0)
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

        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));
        when(dateBalanceServiceMock.findByDate(YESTERDAY)).thenReturn(Optional.of(prevBalance));

        var expected = new BalanceSummaryResponse(
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                new NetChange(new BigDecimal("200000.00"), new BigDecimal("110.00")),
                new PercentageChange(25.0, 20.0)
        );

        assertEquals(expected, insightsService.retrieveBalanceSummary());
    }

    @Test
    void shouldSkipTickerWhenPriceIsNull() {
        // SPY is in the portfolio but returned prices map has a different ticker → SPY skipped
        // totals = 0.00 / 0.00, lastDayChange = 0.0 / 0.0
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("OTHER", new CedearPriceResponse(new BigDecimal("100"), new BigDecimal("1"))));
        when(dateBalanceServiceMock.findByDate(YESTERDAY)).thenReturn(Optional.empty());

        var expected = new BalanceSummaryResponse(
                new Balance(new BigDecimal("0.00"), new BigDecimal("0.00")),
                new NetChange(new BigDecimal("0.00"), new BigDecimal("0.00")),
                new PercentageChange(0.0, 0.0)
        );

        assertEquals(expected, insightsService.retrieveBalanceSummary());
    }

    @Test
    void shouldReturnEmptyWhenNoOwnedCedearsForTopGainer() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = insightsService.findTop24hGainer();

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock, dateBalanceServiceMock);
    }

    @Test
    void shouldReturnTopGainerForOwnedCedears() {
        var arsGainer = new CedearSummaryResponse("SPY", new BigDecimal("50000"), new BigDecimal("1.25"), new BigDecimal("625"));
        var usdGainer = new CedearSummaryResponse("AAPL", new BigDecimal("33"), new BigDecimal("0.75"), new BigDecimal("0.25"));
        var topGainer = new CedearTopGainerResponse(arsGainer, usdGainer);

        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findTop24hGainer(List.of("SPY"))).thenReturn(topGainer);

        var result = insightsService.findTop24hGainer();

        assertFalse(result.isEmpty());
        assertEquals(topGainer, result.get());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).findTop24hGainer(List.of("SPY"));
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedearsForTopCedears() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = insightsService.retrieveTopCedears(Currency.ARS);

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock, dateBalanceServiceMock);
    }

    @Test
    void shouldReturnTopCedearsOrderedByArsBalance() {
        // SPY: qty=20, ars=50000 → 1000000.00 (66.67%)
        // AAPL: qty=5,  ars=20000 → 100000.00  (6.67%)
        // QQQ:  qty=10, ars=40000 → 400000.00  (26.67%)
        // expected order: SPY, QQQ, AAPL
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var qqq = new CedearEntity(UUID.randomUUID(), "QQQ", 10L, TestUtils.brokerEntity());

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl, qqq));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection()))
                .thenReturn(Map.of(
                        "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                        "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14")),
                        "QQQ", new CedearPriceResponse(new BigDecimal("40000"), new BigDecimal("25"))
                ));

        var result = insightsService.retrieveTopCedears(Currency.ARS);

        assertEquals(3, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals("QQQ", result.get(1).ticker());
        assertEquals("AAPL", result.get(2).ticker());
        assertEquals("1000000.00", result.getFirst().balance());
        assertEquals("400000.00", result.get(1).balance());
        assertEquals("100000.00", result.get(2).balance());
        assertEquals(66.67, result.getFirst().percentage());
        assertEquals(26.67, result.get(1).percentage());
        assertEquals(6.67, result.get(2).percentage());
    }

    @Test
    void shouldReturnTopCedearsOrderedByUsdBalance() {
        // SPY: qty=20, usd=33   → 660.00   (50.19%)
        // AAPL: qty=5, usd=100  → 500.00   (38.02%)
        // QQQ: qty=10, usd=16   → 160.00   (12.16%) [different from ARS order]
        // expected order: SPY, AAPL, QQQ
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var qqq = new CedearEntity(UUID.randomUUID(), "QQQ", 10L, TestUtils.brokerEntity());

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl, qqq));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection())).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("100")),
                "QQQ", new CedearPriceResponse(new BigDecimal("40000"), new BigDecimal("16"))
        ));

        var result = insightsService.retrieveTopCedears(Currency.USD);

        assertEquals(3, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals("AAPL", result.get(1).ticker());
        assertEquals("QQQ", result.get(2).ticker());
    }

    @Test
    void shouldReturnTopTenPlusOthersWhenMoreThanTenCedears() {
        // 11 cedears: top 10 by ARS balance + Others
        var tickers = List.of("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K");
        var cedears = new ArrayList<CedearEntity>();
        var prices = new HashMap<String, CedearPriceResponse>();

        for (int i = 0; i < tickers.size(); i++) {
            cedears.add(new CedearEntity(UUID.randomUUID(), tickers.get(i), 1L, TestUtils.brokerEntity()));
            // descending ARS prices: A=11000, B=10000, ..., K=1000
            prices.put(tickers.get(i), new CedearPriceResponse(
                    new BigDecimal((tickers.size() - i) * 1000),
                    new BigDecimal("1")
            ));
        }

        // Total ARS = 11000+10000+...+1000 = 66000
        // Top 10: A..J; Others: K (1000)
        when(cedearServiceMock.findAll()).thenReturn(cedears);
        when(cedearsClientMock.retrieveCedearPrices(anyCollection())).thenReturn(prices);

        var result = insightsService.retrieveTopCedears(Currency.ARS);

        assertEquals(11, result.size());
        assertEquals("A", result.getFirst().ticker());
        assertEquals("J", result.get(9).ticker());
        assertEquals("Others", result.get(10).ticker());
        assertEquals("1000.00", result.get(10).balance());
        assertEquals(1.52, result.get(10).percentage()); // 1000/66000*100 ≈ 1.52
    }

    @Test
    void shouldDefaultToZeroCedearWithNullPriceInTopCedears() {
        // SPY has no price entry → defaults to 0; both cedears are returned
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection())).thenReturn(
                Map.of("AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14")))
        );

        var result = insightsService.retrieveTopCedears(Currency.ARS);

        assertEquals(2, result.size());
        assertEquals("AAPL", result.getFirst().ticker());
        assertEquals("SPY", result.get(1).ticker());
        assertEquals(100.0, result.getFirst().percentage());
        assertEquals(0.0, result.get(1).percentage());
    }

    @Test
    void shouldAggregateBalanceWhenSameTickerHeldAtMultipleBrokersForTopCedears() {
        // SPY at Balanz qty=20 + SPY at IOL qty=10, ars=50000 each
        // -> SPY balance = 30 * 50000 = 1500000.00 (100% of total)
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "SPY", 10L, iol);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection()))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));

        var result = insightsService.retrieveTopCedears(Currency.ARS);

        assertEquals(1, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals("1500000.00", result.getFirst().balance());
        assertEquals(100.0, result.getFirst().percentage());
    }

    @Test
    void shouldAggregateUsdBalanceWhenSameTickerHeldAtMultipleBrokersForTopCedears() {
        // SPY at Balanz qty=20 + SPY at IOL qty=10, usd=33 each
        // -> SPY balance = 30 * 33 = 990.00 (100% of total)
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "SPY", 10L, iol);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection()))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));

        var result = insightsService.retrieveTopCedears(Currency.USD);

        assertEquals(1, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals("990.00", result.getFirst().balance());
        assertEquals(100.0, result.getFirst().percentage());
    }

    @Test
    void shouldAggregateAcrossManyBrokersAndKeepPercentagesConsistentForTopCedears() {
        // Balanz: SPY qty=20 ars=50000 -> 1000000.00
        // IOL:    SPY qty=10 ars=50000 ->  500000.00   (SPY total = 1500000, 60%)
        // Balanz: AAPL qty=10 ars=20000 -> 200000.00   (16%)
        // IOL:    AAPL qty=5  ars=20000 -> 100000.00   (AAPL total = 300000, 12%)
        // Balanz: TSLA qty=5  ars=100000 -> 500000.00  (20%)
        // -> Total = 2300000.00 ; top order: SPY (60), TSLA (20), AAPL (12); Others=8%
        // Wait: total here is 100%, only 3 tickers, no Others bucket.
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "SPY", 10L, iol);
        var aaplBalanz = new CedearEntity(UUID.randomUUID(), "AAPL", 10L, balanz);
        var aaplIol = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, iol);
        var tsla = new CedearEntity(UUID.randomUUID(), "TSLA", 5L, balanz);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol, aaplBalanz, aaplIol, tsla));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection()))
                .thenReturn(
                        Map.of(
                                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14")),
                                "TSLA", new CedearPriceResponse(new BigDecimal("100000"), new BigDecimal("65"))
                        )
                );

        var result = insightsService.retrieveTopCedears(Currency.ARS);

        assertEquals(3, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals("1500000.00", result.getFirst().balance());
        assertEquals(65.22, result.getFirst().percentage());

        assertEquals("TSLA", result.get(1).ticker());
        assertEquals("500000.00", result.get(1).balance());
        assertEquals(21.74, result.get(1).percentage());

        assertEquals("AAPL", result.get(2).ticker());
        assertEquals("300000.00", result.get(2).balance());
        assertEquals(13.04, result.get(2).percentage());

        var sumPercentages = result.stream().mapToDouble(TopCedearResponse::percentage).sum();
        assertEquals(100.0, Math.round(sumPercentages * 100.0) / 100.0);
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedearsForBrokerDistribution() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = insightsService.retrieveBrokerBalanceDistribution(Currency.ARS);

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock, dateBalanceServiceMock);
    }

    @Test
    void shouldReturnBrokerBalanceDistributionOrderedByArsBalance() {
        // Balanz:  SPY qty=20, ars=50000 → 1000000.00 (66.67%)
        // IOL:     SPY qty=10, ars=50000 → 500000.00  (33.33%) [same ticker, same price]
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "SPY", 10L, iol);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection()))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));

        var result = insightsService.retrieveBrokerBalanceDistribution(Currency.ARS);

        assertEquals(2, result.size());
        assertEquals("Balanz", result.getFirst().name());
        assertEquals("IOL", result.get(1).name());
        assertEquals("1000000.00", result.getFirst().balance());
        assertEquals("500000.00", result.get(1).balance());
        assertEquals(66.67, result.getFirst().percentage());
        assertEquals(33.33, result.get(1).percentage());
    }

    @Test
    void shouldReturnBrokerBalanceDistributionByUsd() {
        // Balanz: SPY qty=20, usd=33  → 660.00  (78.57%)
        // IOL:    SPY qty=5,  usd=36  → 180.00  (21.43%) [same ticker but different price per test setup]
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, iol);
        // AAPL: qty=5, usd=36 → 180.00

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection())).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("36"))
        ));

        var result = insightsService.retrieveBrokerBalanceDistribution(Currency.USD);

        assertEquals(2, result.size());
        assertEquals("Balanz", result.getFirst().name());
        assertEquals("IOL", result.get(1).name());
        assertEquals("660.00", result.getFirst().balance());
        assertEquals("180.00", result.get(1).balance());
        assertEquals(78.57, result.getFirst().percentage());
        assertEquals(21.43, result.get(1).percentage());
    }

    @Test
    void shouldDefaultToZeroCedearWithNullPriceInBrokerDistribution() {
        // SPY has no price → defaults to 0; both brokers are returned
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, iol);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection()))
                .thenReturn(Map.of("AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14"))));

        var result = insightsService.retrieveBrokerBalanceDistribution(Currency.ARS);

        assertEquals(2, result.size());
        assertEquals("IOL", result.getFirst().name());
        assertEquals("Balanz", result.get(1).name());
        assertEquals(100.0, result.getFirst().percentage());
        assertEquals(0.0, result.get(1).percentage());
    }

    @Test
    void shouldReturnEmptyWhenTotalBalanceIsZeroInBrokerDistribution() {
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.retrieveCedearPrices(anyCollection()))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(BigDecimal.ZERO, BigDecimal.ZERO)));

        var result = insightsService.retrieveBrokerBalanceDistribution(Currency.ARS);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldThrowApiExceptionWhenCedearTickerNotFound() {
        when(cedearServiceMock.findAllByTicker("XYZ")).thenReturn(Collections.emptyList());

        assertThrows(ApiException.class, () -> insightsService.retrieveCedearDetails("XYZ"));

        verify(cedearServiceMock).findAllByTicker("XYZ");
        verifyNoInteractions(cedearsClientMock, dateBalanceServiceMock);
    }

    @Test
    void shouldReturnCedearDetailsWhenSingleBrokerHoldsCedear() {
        // SPY: qty=20, ars=50000, usd=33 → totalArs=1000000.00, totalUsd=660.00, percentage=100.0
        when(cedearServiceMock.findAllByTicker("SPY")).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());

        var result = insightsService.retrieveCedearDetails("SPY");

        var expectedCedearInfo = new CedearInfo(
                "SPY",
                new CurrentPrice("50000", "33"),
                new PercentageChange(1.25, 0.75)
        );
        var expectedBalances = new Balance("1000000.00", "660.00");
        var expectedBrokerHolding = new BrokerHolding("Balanz", 20L, new Balance("1000000.00", "660.00"), 100.0);

        assertEquals(expectedCedearInfo, result.cedearInfo());
        assertEquals(expectedBalances, result.balance());
        assertEquals(1, result.brokers().size());
        assertEquals(expectedBrokerHolding, result.brokers().getFirst());
    }

    @Test
    void shouldReturnCedearDetailsWithCorrectPercentageWhenMultipleBrokersHoldCedear() {
        // SPY: Broker1 qty=10 (50%), Broker2 qty=10 (50%)
        // price: ars=50000, usd=33
        // Broker1 ARS=500000.00, USD=330.00  Broker2 ARS=500000.00, USD=330.00
        // total ARS=1000000.00, USD=660.00
        var broker1 = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var broker2 = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spy1 = new CedearEntity(UUID.randomUUID(), "SPY", 10L, broker1);
        var spy2 = new CedearEntity(UUID.randomUUID(), "SPY", 10L, broker2);

        when(cedearServiceMock.findAllByTicker("SPY")).thenReturn(List.of(spy1, spy2));
        when(cedearsClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());

        var result = insightsService.retrieveCedearDetails("SPY");

        assertEquals(new Balance("1000000.00", "660.00"), result.balance());
        assertEquals(2, result.brokers().size());

        var balanz = result.brokers().stream().filter(b -> b.name().equals("Balanz")).findFirst().orElseThrow();
        var iol = result.brokers().stream().filter(b -> b.name().equals("IOL")).findFirst().orElseThrow();

        assertEquals(10L, balanz.quantity());
        assertEquals(new Balance("500000.00", "330.00"), balanz.balance());
        assertEquals(50.0, balanz.percentage());

        assertEquals(10L, iol.quantity());
        assertEquals(new Balance("500000.00", "330.00"), iol.balance());
        assertEquals(50.0, iol.percentage());
    }

    @Test
    @DisplayName("ONE_WEEK: should return empty when no records found for historical balances")
    void shouldReturnEmptyWhenNoRecordsFoundForHistoricalBalances() {
        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 19),
                LocalDate.of(2026, Month.APRIL, 20),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 23),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(Collections.emptyList());

        var result = insightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("ONE_WEEK: should return empty when only one record found for historical balances")
    void shouldReturnEmptyWhenOnlyOneRecordFoundForHistoricalBalances() {
        var singleRecord = List.of(
                new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000"), new BigDecimal("10"), LocalDate.of(2026, Month.APRIL, 18))
        );

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 19),
                LocalDate.of(2026, Month.APRIL, 20),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 23),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(singleRecord);

        var result = insightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("ONE_WEEK: should return historical balances when multiple records found")
    void shouldReturnHistoricalBalancesWhenMultipleRecordsFound() {
        // ONE_WEEK: days=7, targetPoints=7
        // clock is fixed at 2026-04-25, so from = 2026-04-18
        // sample dates (totalDays=7, points=7): 04-18, 04-19, 04-20, 04-22, 04-23, 04-24, 04-25
        // DB returns 3 records sorted ASC: 18th, 22nd, 25th
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 18));
        var middle = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1050.00"), new BigDecimal("10.50"), LocalDate.of(2026, Month.APRIL, 22));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1200.00"), new BigDecimal("12.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 19),
                LocalDate.of(2026, Month.APRIL, 20),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 23),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, middle, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isPresent());
        var balances = result.get();

        // entries sorted ASC (oldest first)
        assertEquals(3, balances.balances().size());
        assertEquals("2026-04-18", balances.balances().getFirst().date());
        assertEquals("2026-04-22", balances.balances().get(1).date());
        assertEquals("2026-04-25", balances.balances().get(2).date());

        assertEquals("1200.00", balances.balances().get(2).balance().ars());
        assertEquals("12.00", balances.balances().get(2).balance().usd());

        // arsChange = (1200 - 1000) / 1000 * 100 = 20.00
        assertEquals(20.0, balances.change().arsChange());
        // usdChange = (12 - 10) / 10 * 100 = 20.00
        assertEquals(20.0, balances.change().usdChange());

        // arsDifference = 1200 - 1000 = 200.00
        assertEquals("200.00", balances.priceDifference().arsDifference());
        // usdDifference = 12 - 10 = 2.00
        assertEquals("2.00", balances.priceDifference().usdDifference());
    }

    @Test
    @DisplayName("LAST_DAY: should return historical balances when both ends are found")
    void shouldReturnHistoricalBalancesForLastDay() {
        // LAST_DAY: days=1, targetPoints=2 → sample dates: [04-24, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 24));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1100.00"), new BigDecimal("11.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.LAST_DAY);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2026-04-24", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        assertEquals("1100.00", balances.balances().get(1).balance().ars());
        assertEquals("11.00", balances.balances().get(1).balance().usd());
        // arsChange = (1100 - 1000) / 1000 * 100 = 10.00
        assertEquals(10.0, balances.change().arsChange());
        assertEquals(10.0, balances.change().usdChange());
        assertEquals("100.00", balances.priceDifference().arsDifference());
        assertEquals("1.00", balances.priceDifference().usdDifference());
    }

    @Test
    @DisplayName("THREE_DAYS: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForThreeDays() {
        // THREE_DAYS: days=3, targetPoints=3 → sample dates: [04-22, 04-24, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("900.00"), new BigDecimal("9.00"), LocalDate.of(2026, Month.APRIL, 22));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1080.00"), new BigDecimal("10.80"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.THREE_DAYS);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2026-04-22", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (1080 - 900) / 900 * 100 = 20.00
        assertEquals(20.0, balances.change().arsChange());
        assertEquals(20.0, balances.change().usdChange());
        assertEquals("180.00", balances.priceDifference().arsDifference());
        assertEquals("1.80", balances.priceDifference().usdDifference());
    }

    @Test
    @DisplayName("ONE_MONTH: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForOneMonth() {
        // ONE_MONTH: days=30, targetPoints=10
        // sample dates: [03-26, 03-29, 04-02, 04-05, 04-08, 04-12, 04-15, 04-18, 04-22, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("800.00"), new BigDecimal("8.00"), LocalDate.of(2026, Month.MARCH, 26));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.MARCH, 26),
                LocalDate.of(2026, Month.MARCH, 29),
                LocalDate.of(2026, Month.APRIL, 2),
                LocalDate.of(2026, Month.APRIL, 5),
                LocalDate.of(2026, Month.APRIL, 8),
                LocalDate.of(2026, Month.APRIL, 12),
                LocalDate.of(2026, Month.APRIL, 15),
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.ONE_MONTH);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2026-03-26", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (1000 - 800) / 800 * 100 = 25.00
        assertEquals(25.0, balances.change().arsChange());
        assertEquals(25.0, balances.change().usdChange());
        assertEquals("200.00", balances.priceDifference().arsDifference());
        assertEquals("2.00", balances.priceDifference().usdDifference());
    }

    @Test
    @DisplayName("THREE_MONTHS: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForThreeMonths() {
        // THREE_MONTHS: days=90, targetPoints=12
        // sample dates: [01-25, 02-02, 02-10, 02-19, 02-27, 03-07, 03-15, 03-23, 03-31, 04-09, 04-17, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("500.00"), new BigDecimal("5.00"), LocalDate.of(2026, Month.JANUARY, 25));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.JANUARY, 25),
                LocalDate.of(2026, Month.FEBRUARY, 2),
                LocalDate.of(2026, Month.FEBRUARY, 10),
                LocalDate.of(2026, Month.FEBRUARY, 19),
                LocalDate.of(2026, Month.FEBRUARY, 27),
                LocalDate.of(2026, Month.MARCH, 7),
                LocalDate.of(2026, Month.MARCH, 15),
                LocalDate.of(2026, Month.MARCH, 23),
                LocalDate.of(2026, Month.MARCH, 31),
                LocalDate.of(2026, Month.APRIL, 9),
                LocalDate.of(2026, Month.APRIL, 17),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.THREE_MONTHS);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2026-01-25", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (1000 - 500) / 500 * 100 = 100.00
        assertEquals(100.0, balances.change().arsChange());
        assertEquals(100.0, balances.change().usdChange());
        assertEquals("500.00", balances.priceDifference().arsDifference());
        assertEquals("5.00", balances.priceDifference().usdDifference());
    }

    @Test
    @DisplayName("SIX_MONTHS: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForSixMonths() {
        // SIX_MONTHS: days=180, targetPoints=15
        // sample dates: [2025-10-27, 11-09, 11-22, 12-05, 12-17, 12-30, 2026-01-12, 01-25, 02-07, 02-20, 03-05, 03-17, 03-30, 04-12, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("400.00"), new BigDecimal("4.00"), LocalDate.of(2025, Month.OCTOBER, 27));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("600.00"), new BigDecimal("6.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2025, Month.OCTOBER, 27),
                LocalDate.of(2025, Month.NOVEMBER, 9),
                LocalDate.of(2025, Month.NOVEMBER, 22),
                LocalDate.of(2025, Month.DECEMBER, 5),
                LocalDate.of(2025, Month.DECEMBER, 17),
                LocalDate.of(2025, Month.DECEMBER, 30),
                LocalDate.of(2026, Month.JANUARY, 12),
                LocalDate.of(2026, Month.JANUARY, 25),
                LocalDate.of(2026, Month.FEBRUARY, 7),
                LocalDate.of(2026, Month.FEBRUARY, 20),
                LocalDate.of(2026, Month.MARCH, 5),
                LocalDate.of(2026, Month.MARCH, 17),
                LocalDate.of(2026, Month.MARCH, 30),
                LocalDate.of(2026, Month.APRIL, 12),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.SIX_MONTHS);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2025-10-27", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (600 - 400) / 400 * 100 = 50.00
        assertEquals(50.0, balances.change().arsChange());
        assertEquals(50.0, balances.change().usdChange());
        assertEquals("200.00", balances.priceDifference().arsDifference());
        assertEquals("2.00", balances.priceDifference().usdDifference());
    }

    @Test
    @DisplayName("ONE_YEAR: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForOneYear() {
        // ONE_YEAR: days=365, targetPoints=20
        // sample dates: [2025-04-25, 05-14, 06-02, 06-22, 07-11, 07-30, 08-18, 09-06, 09-26, 10-15, 11-03, 11-22, 12-12, 12-31, 2026-01-19, 02-07, 02-26, 03-18, 04-06, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("200.00"), new BigDecimal("2.00"), LocalDate.of(2025, Month.APRIL, 25));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2025, Month.APRIL, 25),
                LocalDate.of(2025, Month.MAY, 14),
                LocalDate.of(2025, Month.JUNE, 2),
                LocalDate.of(2025, Month.JUNE, 22),
                LocalDate.of(2025, Month.JULY, 11),
                LocalDate.of(2025, Month.JULY, 30),
                LocalDate.of(2025, Month.AUGUST, 18),
                LocalDate.of(2025, Month.SEPTEMBER, 6),
                LocalDate.of(2025, Month.SEPTEMBER, 26),
                LocalDate.of(2025, Month.OCTOBER, 15),
                LocalDate.of(2025, Month.NOVEMBER, 3),
                LocalDate.of(2025, Month.NOVEMBER, 22),
                LocalDate.of(2025, Month.DECEMBER, 12),
                LocalDate.of(2025, Month.DECEMBER, 31),
                LocalDate.of(2026, Month.JANUARY, 19),
                LocalDate.of(2026, Month.FEBRUARY, 7),
                LocalDate.of(2026, Month.FEBRUARY, 26),
                LocalDate.of(2026, Month.MARCH, 18),
                LocalDate.of(2026, Month.APRIL, 6),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.ONE_YEAR);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2025-04-25", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (1000 - 200) / 200 * 100 = 400.00
        assertEquals(400.0, balances.change().arsChange());
        assertEquals(400.0, balances.change().usdChange());
        assertEquals("800.00", balances.priceDifference().arsDifference());
        assertEquals("8.00", balances.priceDifference().usdDifference());
    }

    @Test
    @DisplayName("ONE_WEEK: should return 100% change when oldest balance is zero in historical balances")
    void shouldReturnHundredPercentChangeWhenOldestBalanceIsZeroInHistoricalBalances() {
        var oldest = new DateBalanceEntity(UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, LocalDate.of(2026, Month.APRIL, 18));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("500.00"), new BigDecimal("5.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 19),
                LocalDate.of(2026, Month.APRIL, 20),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 23),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isPresent());
        assertEquals(100.0, result.get().change().arsChange());
        assertEquals(100.0, result.get().change().usdChange());
    }

    @Test
    void shouldGenerateSampleDatesIncludingBothEnds() {
        var from = LocalDate.of(2026, Month.APRIL, 1);
        var to = LocalDate.of(2026, Month.APRIL, 7);

        var dates = insightsService.generateSampleDates(from, to, 3);

        assertEquals(from, dates.getFirst());
        assertEquals(to, dates.getLast());
    }

    @Test
    void shouldGenerateCorrectNumberOfDistinctDates() {
        var from = LocalDate.of(2026, Month.JANUARY, 1);
        var to = LocalDate.of(2026, Month.DECEMBER, 31);

        var dates = insightsService.generateSampleDates(from, to, 12);

        assertEquals(12, dates.size());
    }

    @Test
    void shouldReturnSingleDateWhenPointsIsOne() {
        var from = LocalDate.of(2026, Month.APRIL, 1);
        var to = LocalDate.of(2026, Month.APRIL, 30);

        var dates = insightsService.generateSampleDates(from, to, 1);

        assertEquals(1, dates.size());
        assertEquals(from, dates.getFirst());
    }

    @Test
    void shouldNotContainDuplicatesInGeneratedSampleDates() {
        // Very short range: 1 day, 7 points → many offsets collapse to same date
        var from = LocalDate.of(2026, Month.APRIL, 1);
        var to = LocalDate.of(2026, Month.APRIL, 2);

        var dates = insightsService.generateSampleDates(from, to, 7);

        assertEquals(dates.size(), (int) dates.stream().distinct().count());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = DateRange.class, names = "ALL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Should return empty optional when no records are found for historical balances")
    void shouldReturnEmptyWhenNoRecordsForAllDateRanges(DateRange dateRange) {
        var today = LocalDate.now(clock);
        var from = today.minusDays(dateRange.days);
        var sampleDates = insightsService.generateSampleDates(from, today, dateRange.targetPoints);

        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(Collections.emptyList());

        var result = insightsService.retrieveHistoricalBalances(dateRange);

        assertTrue(result.isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = DateRange.class, names = "ALL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Should return empty optional when only one record is found for historical balances")
    void shouldReturnEmptyWhenOneRecordForAllDateRanges(DateRange dateRange) {
        var today = LocalDate.now(clock);
        var from = today.minusDays(dateRange.days);
        var sampleDates = insightsService.generateSampleDates(from, today, dateRange.targetPoints);
        var singleRecord = List.of(
                new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000"), new BigDecimal("10"), from)
        );

        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(singleRecord);

        var result = insightsService.retrieveHistoricalBalances(dateRange);

        assertTrue(result.isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = DateRange.class, names = "ALL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Should return historical balances with correct change calculations for all date ranges")
    void shouldReturnHistoricalBalancesWithCorrectCalculationsForAllDateRanges(DateRange dateRange) {
        // oldest: ars=1000.00, usd=10.00 | newest: ars=1200.00, usd=12.00
        // arsChange = (1200 - 1000) / 1000 * 100 = 20.00
        // usdChange = (12 - 10) / 10 * 100 = 20.00
        // arsDiff = 200.00 | usdDiff = 2.00
        var today = LocalDate.now(clock);
        var from = today.minusDays(dateRange.days);
        var sampleDates = insightsService.generateSampleDates(from, today, dateRange.targetPoints);
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), from);
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1200.00"), new BigDecimal("12.00"), today);

        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(dateRange);

        assertTrue(result.isPresent());
        var balances = result.get();

        // ASC order: oldest first
        assertEquals(today.toString(), balances.balances().get(1).date());
        assertEquals(from.toString(), balances.balances().getFirst().date());
        assertEquals("1200.00", balances.balances().get(1).balance().ars());
        assertEquals("12.00", balances.balances().get(1).balance().usd());

        assertEquals(20.0, balances.change().arsChange());
        assertEquals(20.0, balances.change().usdChange());
        assertEquals("200.00", balances.priceDifference().arsDifference());
        assertEquals("2.00", balances.priceDifference().usdDifference());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = DateRange.class, names = "ALL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Should return 100% change when oldest balance is zero for all date ranges")
    void shouldReturnHundredPercentChangeWhenOldestIsZeroForAllDateRanges(DateRange dateRange) {
        var today = LocalDate.now(clock);
        var from = today.minusDays(dateRange.days);
        var sampleDates = insightsService.generateSampleDates(from, today, dateRange.targetPoints);
        var oldest = new DateBalanceEntity(UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, from);
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("500.00"), new BigDecimal("5.00"), today);

        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(dateRange);

        assertTrue(result.isPresent());
        assertEquals(100.0, result.get().change().arsChange());
        assertEquals(100.0, result.get().change().usdChange());
    }

    @Test
    @DisplayName("Should return zero change when both oldest and newest balances are zero")
    void shouldReturnZeroChangeWhenBothOldestAndNewestBalancesAreZero() {
        var today = LocalDate.now(clock);
        var from = today.minusDays(DateRange.ONE_WEEK.days);
        var oldest = new DateBalanceEntity(UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, from);
        var newest = new DateBalanceEntity(UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, today);

        when(dateBalanceServiceMock.findByDates(insightsService.generateSampleDates(from, today, DateRange.ONE_WEEK.targetPoints)))
                .thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isPresent());
        assertEquals(0.0, result.get().change().arsChange());
        assertEquals(0.0, result.get().change().usdChange());
    }

    @Test
    @DisplayName("ALL: should return empty when no data exists in DB")
    void shouldReturnEmptyForAllRangeWhenNoData() {
        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.empty());

        var result = insightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("ALL: should return empty when earliest equals latest (single stored date)")
    void shouldReturnEmptyForAllRangeWhenEarliestEqualsLatest() {
        var today = LocalDate.now(clock);

        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.of(today));
        when(dateBalanceServiceMock.findLatestDate()).thenReturn(Optional.of(today));

        var result = insightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("ALL: should return empty when findByDates returns fewer than 2 records")
    void shouldReturnEmptyForAllRangeWhenFewerThanTwoRecords() {
        // from = 2026-03-06 (today - 50), to = 2026-04-25 (today)
        var from = LocalDate.of(2026, Month.MARCH, 6);
        var to = LocalDate.of(2026, Month.APRIL, 25);
        var sampleDates = insightsService.generateSampleDates(from, to, DateRange.ALL.targetPoints);

        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.of(from));
        when(dateBalanceServiceMock.findLatestDate()).thenReturn(Optional.of(to));
        when(dateBalanceServiceMock.findByDates(sampleDates))
                .thenReturn(List.of(new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), from)));

        var result = insightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("ALL: should return historical balances spanning all stored history")
    void shouldReturnHistoricalBalancesForAll() {
        // from = 2026-03-06 (today - 50), to = 2026-04-25 (today)
        // totalDays=50, points=20 → sample dates computed by generateSampleDates
        // arsChange = (1500 - 1000) / 1000 * 100 = 50.00
        // usdChange = (15 - 10) / 10 * 100 = 50.00
        // arsDiff = 500.00 | usdDiff = 5.00
        var from = LocalDate.of(2026, Month.MARCH, 6);
        var to = LocalDate.of(2026, Month.APRIL, 25);
        var sampleDates = insightsService.generateSampleDates(from, to, DateRange.ALL.targetPoints);
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), from);
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1500.00"), new BigDecimal("15.00"), to);

        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.of(from));
        when(dateBalanceServiceMock.findLatestDate()).thenReturn(Optional.of(to));
        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(List.of(oldest, newest));

        var result = insightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isPresent());

        var balances = result.get();
        var firstBalance = balances.balances().getFirst();
        var secondBalance = balances.balances().get(1);

        assertEquals(2, balances.balances().size());
        assertEquals(from.toString(), firstBalance.date());
        assertEquals("1000.00", firstBalance.balance().ars());
        assertEquals("10.00", firstBalance.balance().usd());
        assertEquals(to.toString(), secondBalance.date());
        assertEquals("1500.00", secondBalance.balance().ars());
        assertEquals("15.00", secondBalance.balance().usd());

        assertEquals(50.0, balances.change().arsChange());
        assertEquals(50.0, balances.change().usdChange());
        assertEquals("500.00", balances.priceDifference().arsDifference());
        assertEquals("5.00", balances.priceDifference().usdDifference());
    }
}
