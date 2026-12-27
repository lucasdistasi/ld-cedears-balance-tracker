package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.mapper.PortfolioInsightsMapper;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.BrokerSummary;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerCedearHolding;
import com.distasilucas.model.response.insights.BrokerPortfolioInsightsResponse;
import com.distasilucas.model.response.insights.NetChange;
import com.distasilucas.model.response.insights.PercentageAllocation;
import com.distasilucas.model.response.insights.PercentageChange;
import com.distasilucas.model.response.insights.TopCedearResponse;
import com.distasilucas.service.external.CedearsServiceClient;
import jakarta.ws.rs.core.Response;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioInsightsServiceTest {

    @Mock
    private CedearService cedearServiceMock;

    @Mock
    private CedearsServiceClient cedearsClientMock;

    @Mock
    private DateBalanceService dateBalanceServiceMock;

    @Mock
    private BrokerService brokerServiceMock;

    private final Clock clock = Clock.fixed(Instant.parse("2026-04-25T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate YESTERDAY = LocalDate.of(2026, Month.APRIL, 24);

    private PortfolioInsightsService portfolioInsightsService;

    @BeforeEach
    void setUp() {
        portfolioInsightsService = new PortfolioInsightsService(
                clock,
                cedearServiceMock,
                brokerServiceMock,
                dateBalanceServiceMock,
                cedearsClientMock,
                new PortfolioInsightsMapper()
        );
    }

    @Test
    void shouldReturnZeroBalanceWhenNoOwnedCedears() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = portfolioInsightsService.retrieveBalanceSummary();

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

        assertEquals(expected, portfolioInsightsService.retrieveBalanceSummary());
        var inOrder = inOrder(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock);
        inOrder.verify(cedearServiceMock).findAll();
        inOrder.verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
        inOrder.verify(dateBalanceServiceMock).findByDate(YESTERDAY);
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

        assertEquals(expected, portfolioInsightsService.retrieveBalanceSummary());

        var inOrder = inOrder(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock);
        inOrder.verify(cedearServiceMock).findAll();
        inOrder.verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
        inOrder.verify(dateBalanceServiceMock).findByDate(YESTERDAY);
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

        assertEquals(expected, portfolioInsightsService.retrieveBalanceSummary());

        var inOrder = inOrder(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock);
        inOrder.verify(cedearServiceMock).findAll();
        inOrder.verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
        inOrder.verify(dateBalanceServiceMock).findByDate(YESTERDAY);
    }

    @Test
    void shouldDefaultMissingCurrencyPriceToZeroInBalanceSummary() {
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(null, new BigDecimal("33"))));
        when(dateBalanceServiceMock.findByDate(YESTERDAY)).thenReturn(Optional.empty());

        var expected = new BalanceSummaryResponse(
                new Balance(new BigDecimal("0.00"), new BigDecimal("660.00")),
                new NetChange(new BigDecimal("0.00"), new BigDecimal("660.00")),
                new PercentageChange(0.0, 100.0)
        );

        assertEquals(expected, portfolioInsightsService.retrieveBalanceSummary());

        var inOrder = inOrder(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock);
        inOrder.verify(cedearServiceMock).findAll();
        inOrder.verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
        inOrder.verify(dateBalanceServiceMock).findByDate(YESTERDAY);
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedearsForTopCedears() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = portfolioInsightsService.retrieveTopCedears();

        assertTrue(result.ars().isEmpty());
        assertTrue(result.usd().isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock, dateBalanceServiceMock);
    }

    @Test
    void shouldReturnEmptyListWhenTotalBalanceIsZeroForTopCedears() {
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(BigDecimal.ZERO, BigDecimal.ZERO)));

        var result = portfolioInsightsService.retrieveTopCedears();

        assertTrue(result.ars().isEmpty());
        assertTrue(result.usd().isEmpty());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
        verifyNoInteractions(dateBalanceServiceMock, brokerServiceMock);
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
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "AAPL", "QQQ")))
                .thenReturn(Map.of(
                        "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                        "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14")),
                        "QQQ", new CedearPriceResponse(new BigDecimal("40000"), new BigDecimal("25"))
                ));

        var result = portfolioInsightsService.retrieveTopCedears().ars();

        assertEquals(3, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals("QQQ", result.get(1).ticker());
        assertEquals("AAPL", result.get(2).ticker());
        assertEquals(new BigDecimal("1000000.00"), result.getFirst().balance());
        assertEquals(new BigDecimal("400000.00"), result.get(1).balance());
        assertEquals(new BigDecimal("100000.00"), result.get(2).balance());
        assertEquals(66.67, result.getFirst().percentage());
        assertEquals(26.67, result.get(1).percentage());
        assertEquals(6.67, result.get(2).percentage());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL", "QQQ"));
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
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "AAPL", "QQQ"))).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("100")),
                "QQQ", new CedearPriceResponse(new BigDecimal("40000"), new BigDecimal("16"))
        ));

        var result = portfolioInsightsService.retrieveTopCedears().usd();

        assertEquals(3, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals("AAPL", result.get(1).ticker());
        assertEquals("QQQ", result.get(2).ticker());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL", "QQQ"));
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
        when(cedearsClientMock.retrieveCedearPrices(Set.copyOf(tickers))).thenReturn(prices);

        var result = portfolioInsightsService.retrieveTopCedears().ars();

        assertEquals(11, result.size());
        assertEquals("A", result.getFirst().ticker());
        assertEquals("J", result.get(9).ticker());
        assertEquals("Others", result.get(10).ticker());
        assertEquals(new BigDecimal("1000.00"), result.get(10).balance());
        assertEquals(1.52, result.get(10).percentage()); // 1000/66000*100 ≈ 1.52
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.copyOf(tickers));
    }

    @Test
    void shouldDefaultToZeroCedearWithNullPriceInTopCedears() {
        // SPY has no price entry → defaults to 0; both cedears are returned
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "AAPL")))
                .thenReturn(Map.of("AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14"))));

        var result = portfolioInsightsService.retrieveTopCedears().ars();

        assertEquals(2, result.size());
        assertEquals("AAPL", result.getFirst().ticker());
        assertEquals("SPY", result.get(1).ticker());
        assertEquals(100.0, result.getFirst().percentage());
        assertEquals(0.0, result.get(1).percentage());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL"));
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
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));

        var result = portfolioInsightsService.retrieveTopCedears().ars();

        assertEquals(1, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals(new BigDecimal("1500000.00"), result.getFirst().balance());
        assertEquals(100.0, result.getFirst().percentage());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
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
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));

        var result = portfolioInsightsService.retrieveTopCedears().usd();

        assertEquals(1, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals(new BigDecimal("990.00"), result.getFirst().balance());
        assertEquals(100.0, result.getFirst().percentage());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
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
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "AAPL", "TSLA")))
                .thenReturn(
                        Map.of(
                                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14")),
                                "TSLA", new CedearPriceResponse(new BigDecimal("100000"), new BigDecimal("65"))
                        )
                );

        var result = portfolioInsightsService.retrieveTopCedears().ars();

        assertEquals(3, result.size());
        assertEquals("SPY", result.getFirst().ticker());
        assertEquals(new BigDecimal("1500000.00"), result.getFirst().balance());
        assertEquals(65.22, result.getFirst().percentage());

        assertEquals("TSLA", result.get(1).ticker());
        assertEquals(new BigDecimal("500000.00"), result.get(1).balance());
        assertEquals(21.74, result.get(1).percentage());

        assertEquals("AAPL", result.get(2).ticker());
        assertEquals(new BigDecimal("300000.00"), result.get(2).balance());
        assertEquals(13.04, result.get(2).percentage());

        var sumPercentages = result.stream().mapToDouble(TopCedearResponse::percentage).sum();
        assertEquals(100.0, Math.round(sumPercentages * 100.0) / 100.0);
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL", "TSLA"));
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedearsForBrokerDistribution() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = portfolioInsightsService.retrieveBrokerBalanceDistribution();

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock, dateBalanceServiceMock);
    }

    @Test
    void shouldAggregatePrecisePositionValuesBeforeRoundingDistributionBalances() {
        var balanz = TestUtils.brokerEntity();
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyAtBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 1L, balanz);
        var spyAtIol = new CedearEntity(UUID.randomUUID(), "SPY", 1L, iol);
        var aaplAtBalanz = new CedearEntity(UUID.randomUUID(), "AAPL", 1L, balanz);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyAtBalanz, spyAtIol, aaplAtBalanz));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "AAPL")))
                .thenReturn(Map.of(
                        "SPY", new CedearPriceResponse(new BigDecimal("0.005"), new BigDecimal("0.005")),
                        "AAPL", new CedearPriceResponse(new BigDecimal("0.005"), new BigDecimal("0.005"))
                ));

        var topCedears = portfolioInsightsService.retrieveTopCedears().ars();
        var brokerDistribution = portfolioInsightsService.retrieveBrokerBalanceDistribution();

        // SPY's precise value is 0.005 + 0.005 = 0.01 before rounding for display.
        assertEquals("SPY", topCedears.getFirst().ticker());
        assertEquals(new BigDecimal("0.01"), topCedears.getFirst().balance());
        assertEquals(66.67, topCedears.getFirst().percentage());
        assertEquals(new BigDecimal("0.01"), topCedears.get(1).balance());
        assertEquals(33.33, topCedears.get(1).percentage());

        // Balanz's precise value is 0.005 + 0.005 = 0.01 before rounding for display.
        assertEquals("Balanz", brokerDistribution.getFirst().name());
        assertEquals(new Balance(new BigDecimal("0.01"), new BigDecimal("0.01")), brokerDistribution.getFirst().balance());
        assertEquals(new PercentageAllocation(66.67, 66.67), brokerDistribution.getFirst().percentage());
        assertEquals("IOL", brokerDistribution.get(1).name());
        assertEquals(new Balance(new BigDecimal("0.01"), new BigDecimal("0.01")), brokerDistribution.get(1).balance());
        assertEquals(new PercentageAllocation(33.33, 33.33), brokerDistribution.get(1).percentage());

        var inOrder = inOrder(cedearServiceMock, cedearsClientMock);
        inOrder.verify(cedearServiceMock).findAll();
        inOrder.verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL"));
        inOrder.verify(cedearServiceMock).findAll();
        inOrder.verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL"));
    }

    @Test
    void shouldReturnBrokerBalanceDistributionInBothCurrenciesOrderedByBrokerName() {
        // Balanz:  SPY qty=20, ars=50000 → 1000000.00 (66.67%)
        // IOL:     SPY qty=10, ars=50000 → 500000.00  (33.33%) [same ticker, same price]
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "SPY", 10L, iol);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));

        var result = portfolioInsightsService.retrieveBrokerBalanceDistribution();

        assertEquals(2, result.size());
        assertEquals("Balanz", result.getFirst().name());
        assertEquals("IOL", result.get(1).name());
        assertEquals(new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")), result.getFirst().balance());
        assertEquals(new Balance(new BigDecimal("500000.00"), new BigDecimal("330.00")), result.get(1).balance());
        assertEquals(new PercentageAllocation(66.67, 66.67), result.getFirst().percentage());
        assertEquals(new PercentageAllocation(33.33, 33.33), result.get(1).percentage());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
    }

    @Test
    void shouldAggregateDifferentCedearsHeldAtTheSameBroker() {
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spy = new CedearEntity(UUID.randomUUID(), "SPY", 2L, balanz);
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 4L, balanz);
        var qqq = new CedearEntity(UUID.randomUUID(), "QQQ", 2L, iol);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl, qqq));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "AAPL", "QQQ"))).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("10"), new BigDecimal("1")),
                "AAPL", new CedearPriceResponse(new BigDecimal("5"), new BigDecimal("1")),
                "QQQ", new CedearPriceResponse(new BigDecimal("10"), new BigDecimal("1"))
        ));

        var result = portfolioInsightsService.retrieveBrokerBalanceDistribution();

        assertEquals(2, result.size());
        assertEquals("Balanz", result.getFirst().name());
        assertEquals(new Balance(new BigDecimal("40.00"), new BigDecimal("6.00")), result.getFirst().balance());
        assertEquals(new PercentageAllocation(66.67, 75.0), result.getFirst().percentage());
        assertEquals("IOL", result.get(1).name());
        assertEquals(new Balance(new BigDecimal("20.00"), new BigDecimal("2.00")), result.get(1).balance());
        assertEquals(new PercentageAllocation(33.33, 25.0), result.get(1).percentage());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL", "QQQ"));
    }

    @Test
    void shouldReturnBrokerBalanceDistributionInBothCurrencies() {
        // Balanz: SPY qty=20, usd=33  → 660.00  (78.57%)
        // IOL:    SPY qty=5,  usd=36  → 180.00  (21.43%) [same ticker but different price per test setup]
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, iol);
        // AAPL: qty=5, usd=36 → 180.00

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "AAPL"))).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("36"))
        ));

        var result = portfolioInsightsService.retrieveBrokerBalanceDistribution();

        assertEquals(2, result.size());
        assertEquals("Balanz", result.getFirst().name());
        assertEquals("IOL", result.get(1).name());
        assertEquals(new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")), result.getFirst().balance());
        assertEquals(new Balance(new BigDecimal("100000.00"), new BigDecimal("180.00")), result.get(1).balance());
        assertEquals(new PercentageAllocation(90.91, 78.57), result.getFirst().percentage());
        assertEquals(new PercentageAllocation(9.09, 21.43), result.get(1).percentage());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL"));
    }

    @Test
    void shouldDefaultToZeroCedearWithNullPriceInBrokerDistribution() {
        // SPY has no price → defaults to 0; both brokers are returned
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, iol);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "AAPL")))
                .thenReturn(Map.of("AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14"))));

        var result = portfolioInsightsService.retrieveBrokerBalanceDistribution();

        assertEquals(2, result.size());
        assertEquals("Balanz", result.getFirst().name());
        assertEquals("IOL", result.get(1).name());
        assertEquals(new PercentageAllocation(0.0, 0.0), result.getFirst().percentage());
        assertEquals(new PercentageAllocation(100.0, 100.0), result.get(1).percentage());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "AAPL"));
    }

    @Test
    void shouldReturnEmptyWhenTotalBalanceIsZeroInBrokerDistribution() {
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY")))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(BigDecimal.ZERO, BigDecimal.ZERO)));

        var result = portfolioInsightsService.retrieveBrokerBalanceDistribution();

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY"));
    }

    @Test
    void shouldReturnBrokerPortfolioInsightsWithBalancesAndPerCurrencyAllocations() {
        var broker = TestUtils.brokerEntity();
        var spy = new CedearEntity(UUID.randomUUID(), "SPY", 20L, broker);
        var qqq = new CedearEntity(UUID.randomUUID(), "QQQ", 5L, broker);

        when(brokerServiceMock.findById(TestUtils.BROKER_ID)).thenReturn(TestUtils.broker());
        when(cedearServiceMock.findAllByBrokerId(TestUtils.BROKER_ID)).thenReturn(List.of(spy, qqq));
        when(cedearsClientMock.retrieveCedearPrices(Set.of("SPY", "QQQ"))).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("75000"), new BigDecimal("62.50")),
                "QQQ", new CedearPriceResponse(new BigDecimal("158000"), new BigDecimal("131.60"))
        ));

        var expected = new BrokerPortfolioInsightsResponse(
                new BrokerSummary(TestUtils.BROKER_ID, "Balanz"),
                new Balance(new BigDecimal("2290000.00"), new BigDecimal("1908.00")),
                List.of(
                        new BrokerCedearHolding(
                                "SPY",
                                20L,
                                new Balance(new BigDecimal("1500000.00"), new BigDecimal("1250.00")),
                                new PercentageAllocation(65.5, 65.51)
                        ),
                        new BrokerCedearHolding(
                                "QQQ",
                                5L,
                                new Balance(new BigDecimal("790000.00"), new BigDecimal("658.00")),
                                new PercentageAllocation(34.5, 34.49)
                        )
                )
        );

        assertEquals(Optional.of(expected), portfolioInsightsService.retrieveBrokerPortfolioInsights(TestUtils.BROKER_ID));

        var inOrder = inOrder(brokerServiceMock, cedearServiceMock, cedearsClientMock);
        inOrder.verify(brokerServiceMock).findById(TestUtils.BROKER_ID);
        inOrder.verify(cedearServiceMock).findAllByBrokerId(TestUtils.BROKER_ID);
        inOrder.verify(cedearsClientMock).retrieveCedearPrices(Set.of("SPY", "QQQ"));
    }

    @Test
    void shouldReturnEmptyBrokerInsightsWhenExistingBrokerHasNoCedears() {
        when(brokerServiceMock.findById(TestUtils.BROKER_ID)).thenReturn(TestUtils.broker());
        when(cedearServiceMock.findAllByBrokerId(TestUtils.BROKER_ID)).thenReturn(Collections.emptyList());

        var result = portfolioInsightsService.retrieveBrokerPortfolioInsights(TestUtils.BROKER_ID);

        assertTrue(result.isEmpty());
        verify(brokerServiceMock).findById(TestUtils.BROKER_ID);
        verify(cedearServiceMock).findAllByBrokerId(TestUtils.BROKER_ID);
        verifyNoInteractions(cedearsClientMock);
    }

    @Test
    void shouldCheckBrokerExistsBeforeRetrievingItsCedears() {
        when(brokerServiceMock.findById(TestUtils.BROKER_ID))
                .thenThrow(new ApiException("Broker not found", Response.Status.NOT_FOUND));

        var exception = assertThrows(
                ApiException.class,
                () -> portfolioInsightsService.retrieveBrokerPortfolioInsights(TestUtils.BROKER_ID)
        );

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        verify(brokerServiceMock).findById(TestUtils.BROKER_ID);
        verifyNoInteractions(cedearServiceMock, cedearsClientMock);
    }
}
