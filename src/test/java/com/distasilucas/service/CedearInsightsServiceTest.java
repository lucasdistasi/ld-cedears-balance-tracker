package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.mapper.CedearInsightsMapper;
import com.distasilucas.model.Currency;
import com.distasilucas.model.external.AveragePriceResponse;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearCurrentPriceRequest;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.external.HistoricalAverageBuySellPriceResponse;
import com.distasilucas.model.external.HistoricalCedearSummaryResponse;
import com.distasilucas.model.external.HistoricalPnlResponse;
import com.distasilucas.model.external.LastDayChange;
import com.distasilucas.model.external.PnlByCurrency;
import com.distasilucas.model.external.Price;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerHolding;
import com.distasilucas.model.response.insights.CedearChangeResponse;
import com.distasilucas.model.response.insights.CedearHistoricalSummary;
import com.distasilucas.model.response.insights.CedearInfo;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.HistoricalAverageBuySellPrice;
import com.distasilucas.model.response.insights.HistoricalAveragePrice;
import com.distasilucas.model.response.insights.HistoricalPnl;
import com.distasilucas.model.response.insights.HistoricalPnlByCurrency;
import com.distasilucas.model.response.insights.PercentageChange;
import com.distasilucas.model.response.insights.PercentageAllocation;
import com.distasilucas.service.external.CedearsServiceClient;
import com.distasilucas.service.external.TransactionServiceClient;

import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.distasilucas.constants.Constants.TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CedearInsightsServiceTest {

    @Mock
    private CedearService cedearServiceMock;

    @Mock
    private CedearsServiceClient cedearsClientMock;

    @Mock
    private PortfolioValuationService portfolioValuationServiceMock;

    @Mock
    private TransactionServiceClient transactionServiceClientMock;

    private CedearInsightsService cedearInsightsService;

    @BeforeEach
    void setUp() {
        cedearInsightsService = new CedearInsightsService(
                cedearServiceMock,
                cedearsClientMock,
                new CedearInsightsMapper(),
                transactionServiceClientMock,
                portfolioValuationServiceMock
        );
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedears() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        List<CedearsInsightsResponse> result = cedearInsightsService.retrieveAllCedearsInsights();

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock, portfolioValuationServiceMock, transactionServiceClientMock);
    }

    @Test
    void shouldReturnSingleInsightsResponseWithCorrectValuesWhenOneCedear() {
        var cedearEntity = TestUtils.cedearEntity();
        var cedear = TestUtils.cedear();
        var request = Map.of("SPY", new CedearCurrentPriceRequest(new BigDecimal("50000"), new BigDecimal("33")));
        var historicalSummary = new HistoricalCedearSummaryResponse(
                new HistoricalAverageBuySellPriceResponse(
                        new AveragePriceResponse(new BigDecimal("45000"), new BigDecimal("30.50")),
                        new AveragePriceResponse(new BigDecimal("48000"), new BigDecimal("32.50"))
                ),
                new HistoricalPnlResponse(
                        new PnlByCurrency(new BigDecimal("3000"), "6.67", new BigDecimal("5000"), "11.11"),
                        new PnlByCurrency(new BigDecimal("2"), "6.56", new BigDecimal("3.73"), "12.23")
                )
        );
        var expected = new CedearsInsightsResponse(
                "SPY",
                20L,
                new PercentageAllocation(100.0, 100.0),
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33")),
                new PercentageChange(1.25, 0.75),
                20L,
                new CedearHistoricalSummary(
                        new HistoricalAverageBuySellPrice(
                                new HistoricalAveragePrice(new BigDecimal("45000"), new BigDecimal("30.50")),
                                new HistoricalAveragePrice(new BigDecimal("48000"), new BigDecimal("32.50"))
                        ),
                        new HistoricalPnl(
                                new HistoricalPnlByCurrency(new BigDecimal("3000"), "6.67", new BigDecimal("5000"), "11.11"),
                                new HistoricalPnlByCurrency(new BigDecimal("2"), "6.56", new BigDecimal("3.73"), "12.23")
                        )
                )
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(cedearEntity));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(cedear));
        when(portfolioValuationServiceMock.calculateTotalBalances(List.of(cedearEntity), Map.of("SPY", cedear)))
                .thenReturn(Map.entry(new BigDecimal("1000000.00"), new BigDecimal("660.00")));
        when(transactionServiceClientMock.retrieveHistoricalSummary(request)).thenReturn(Map.of("SPY", historicalSummary));

        var result = cedearInsightsService.retrieveAllCedearsInsights();

        assertEquals(List.of(expected), result);
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).findAllByTickers(Set.of("SPY"));
        verify(portfolioValuationServiceMock).calculateTotalBalances(List.of(cedearEntity), Map.of("SPY", cedear));
        verify(transactionServiceClientMock).retrieveHistoricalSummary(request);
    }

    @Test
    void shouldLeaveHistoricalSummaryNullWhenDownstreamOmitsTicker() {
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var spyResponse = TestUtils.cedear();
        var aaplResponse = new CedearClientResponse(
                "AAPL", "Apple Inc.", new Price(new BigDecimal("20000"), new BigDecimal("14")), null, 20L, "RAVA", null
        );
        var request = Map.of(
                "SPY", new CedearCurrentPriceRequest(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearCurrentPriceRequest(new BigDecimal("20000"), new BigDecimal("14"))
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY", "AAPL"))).thenReturn(List.of(spyResponse, aaplResponse));
        when(portfolioValuationServiceMock.calculateTotalBalances(
                List.of(spy, aapl), Map.of("SPY", spyResponse, "AAPL", aaplResponse)
        )).thenReturn(Map.entry(new BigDecimal("1100000.00"), new BigDecimal("730.00")));
        when(transactionServiceClientMock.retrieveHistoricalSummary(request))
                .thenReturn(Map.of("SPY", new HistoricalCedearSummaryResponse(null, null)));

        var result = cedearInsightsService.retrieveAllCedearsInsights();

        assertEquals("AAPL", result.getFirst().ticker());
        assertNull(result.getFirst().historicalSummary());
        assertEquals("SPY", result.get(1).ticker());
        assertEquals(new CedearHistoricalSummary(null, null), result.get(1).historicalSummary());
        verify(transactionServiceClientMock).retrieveHistoricalSummary(request);
    }

    @Test
    void shouldSortInsightsByTickerWhenPricesAreMissing() {
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var qqq = new CedearEntity(UUID.randomUUID(), "QQQ", 2L, TestUtils.brokerEntity());
        var spyResponse = new CedearClientResponse(
                "SPY", "SPDR S&P 500 ETF Trust", new Price(null, null), new LastDayChange(null, null), 20L, "RAVA", null
        );
        var aaplResponse = new CedearClientResponse(
                "AAPL",
                "Apple Inc.",
                new Price(new BigDecimal("20000"), new BigDecimal("14")),
                new LastDayChange(BigDecimal.ONE, BigDecimal.ONE),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
        );
        var qqqResponse = new CedearClientResponse("QQQ", "Invesco QQQ Trust", null, null, 20L, "RAVA", null);

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl, qqq));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY", "AAPL", "QQQ")))
                .thenReturn(List.of(spyResponse, aaplResponse, qqqResponse));
        when(portfolioValuationServiceMock.calculateTotalBalances(
                List.of(spy, aapl, qqq), Map.of("SPY", spyResponse, "AAPL", aaplResponse, "QQQ", qqqResponse)
        )).thenReturn(Map.entry(new BigDecimal("100000"), new BigDecimal("1000")));
        when(transactionServiceClientMock.retrieveHistoricalSummary(Map.of(
                "SPY", new CedearCurrentPriceRequest(null, null),
                "AAPL", new CedearCurrentPriceRequest(new BigDecimal("20000"), new BigDecimal("14")),
                "QQQ", new CedearCurrentPriceRequest(null, null)
        ))).thenReturn(null);

        var result = cedearInsightsService.retrieveAllCedearsInsights();

        assertEquals(3, result.size());
        assertEquals("AAPL", result.getFirst().ticker());
        assertEquals("QQQ", result.get(1).ticker());
        assertEquals("SPY", result.get(2).ticker());
        assertEquals(new Balance(null, null), result.get(1).balance());
        assertEquals(new CurrentPrice(null, null), result.get(1).currentPrice());
        assertEquals(new PercentageChange(0.0, 0.0), result.get(1).lastDayPercentageChange());
        assertEquals(new PercentageAllocation(0.0, 0.0), result.get(1).percentage());
        assertEquals(new Balance(null, null), result.get(2).balance());
        assertEquals(new CurrentPrice(null, null), result.get(2).currentPrice());
        assertEquals(new PercentageChange(0.0, 0.0), result.get(2).lastDayPercentageChange());
        assertTrue(result.stream().allMatch(response -> response.historicalSummary() == null));
        verify(transactionServiceClientMock).retrieveHistoricalSummary(Map.of(
                "SPY", new CedearCurrentPriceRequest(null, null),
                "AAPL", new CedearCurrentPriceRequest(new BigDecimal("20000"), new BigDecimal("14")),
                "QQQ", new CedearCurrentPriceRequest(null, null)
        ));
    }

    @Test
    void shouldSkipOwnedCedearWhenClientReturnsNoInsightsResponse() {
        var spy = TestUtils.cedearEntity();

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(Collections.emptyList());
        when(portfolioValuationServiceMock.calculateTotalBalances(List.of(spy), Map.of()))
                .thenReturn(Map.entry(BigDecimal.ZERO, BigDecimal.ZERO));

        var result = cedearInsightsService.retrieveAllCedearsInsights();

        assertTrue(result.isEmpty());
        verifyNoInteractions(transactionServiceClientMock);
    }

    @Test
    void shouldReturnInsightsWithoutHistoricalSummariesWhenTransactionServiceFails() {
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var spyResponse = TestUtils.cedear();
        var aaplResponse = new CedearClientResponse(
                "AAPL", "Apple Inc.", new Price(new BigDecimal("20000"), new BigDecimal("14")), null, 20L, "RAVA", null
        );
        var cedearResponses = List.of(spyResponse, aaplResponse);
        var request = Map.of(
                "SPY", new CedearCurrentPriceRequest(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearCurrentPriceRequest(new BigDecimal("20000"), new BigDecimal("14"))
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY", "AAPL"))).thenReturn(cedearResponses);
        when(portfolioValuationServiceMock.calculateTotalBalances(
                List.of(spy, aapl), Map.of("SPY", spyResponse, "AAPL", aaplResponse)
        )).thenReturn(Map.entry(new BigDecimal("1100000.00"), new BigDecimal("730.00")));
        when(transactionServiceClientMock.retrieveHistoricalSummary(request))
                .thenThrow(new ApiException(
                        TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE,
                        Response.Status.BAD_GATEWAY
                ));

        var result = cedearInsightsService.retrieveAllCedearsInsights();

        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(response -> response.historicalSummary() == null));
        verify(transactionServiceClientMock).retrieveHistoricalSummary(request);
    }

    @Test
    void shouldReturnZeroPercentageWhenTotalBalanceIsZero() {
        var spy = TestUtils.cedearEntity();
        var spyResponse = TestUtils.cedear();

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(spyResponse));
        when(portfolioValuationServiceMock.calculateTotalBalances(List.of(spy), Map.of("SPY", spyResponse)))
                .thenReturn(Map.entry(BigDecimal.ZERO, BigDecimal.ZERO));

        var result = cedearInsightsService.retrieveAllCedearsInsights();

        assertEquals(new PercentageAllocation(0.0, 0.0), result.getFirst().percentage());
    }

    @Test
    void shouldReturnZeroPercentageWhenTotalBalanceIsMissing() {
        var spy = TestUtils.cedearEntity();
        var spyResponse = TestUtils.cedear();

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(spyResponse));
        when(portfolioValuationServiceMock.calculateTotalBalances(List.of(spy), Map.of("SPY", spyResponse)))
                .thenReturn(new AbstractMap.SimpleEntry<>(null, new BigDecimal("660.00")));

        var result = cedearInsightsService.retrieveAllCedearsInsights();

        assertEquals(new PercentageAllocation(0.0, 100.0), result.getFirst().percentage());
    }

    @Test
    void shouldReturnEmptyListWhenNoOwnedCedearsForChanges() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = cedearInsightsService.retrieveCedearsChange(Currency.USD);

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock);
    }

    @Test
    void shouldReturnDistinctCedearChangesOrderedByUsdPercentageDescending() {
        var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
        var spyBalanz = new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz);
        var spyIol = new CedearEntity(UUID.randomUUID(), "SPY", 10L, iol);
        var aaplBalanz = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, balanz);
        var aaplResponse = new CedearClientResponse(
                "AAPL",
                "Apple Inc.",
                new Price(new BigDecimal("20000"), new BigDecimal("14.00")),
                new LastDayChange(new BigDecimal("2.50"), new BigDecimal("3.25")),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(spyBalanz, spyIol, aaplBalanz));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY", "AAPL"))).thenReturn(List.of(TestUtils.cedear(), aaplResponse));

        var result = cedearInsightsService.retrieveCedearsChange(Currency.USD);

        assertEquals(2, result.size());
        assertEquals("AAPL", result.getFirst().id());
        assertEquals(3.25, result.getFirst().percentageChange24h().usd());
        assertEquals(new BigDecimal("14.00"), result.getFirst().currentPrice().usd());
        assertEquals("SPY", result.get(1).id());
        assertEquals(0.75, result.get(1).percentageChange24h().usd());
        assertEquals(new BigDecimal("33"), result.get(1).currentPrice().usd());
        verify(cedearsClientMock).findAllByTickers(Set.of("SPY", "AAPL"));
    }

    @Test
    void shouldSortCedearChangesByUsdDescendingThenTicker() {
        givenCedearChangesWithCurrencyDependentOrder();

        var result = cedearInsightsService.retrieveCedearsChange(Currency.USD);

        assertEquals(List.of("AAPL", "MSFT", "SPY"), result.stream().map(CedearChangeResponse::id).toList());
    }

    @Test
    void shouldSortCedearChangesByArsDescendingThenTicker() {
        givenCedearChangesWithCurrencyDependentOrder();

        var result = cedearInsightsService.retrieveCedearsChange(Currency.ARS);

        assertEquals(List.of("SPY", "AAPL", "MSFT"), result.stream().map(CedearChangeResponse::id).toList());
    }

    @Test
    void shouldReturnBothCurrenciesForCedearChanges() {
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(TestUtils.cedear()));

        var result = cedearInsightsService.retrieveCedearsChange(Currency.USD);

        assertEquals(List.of(new CedearChangeResponse(
                "SPY",
                new PercentageChange(1.25, 0.75),
                new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33"))
        )), result);
        verify(cedearsClientMock).findAllByTickers(Set.of("SPY"));
    }

    @Test
    void shouldKeepFirstResponseWhenClientReturnsDuplicateCedearTickers() {
        var firstResponse = new CedearClientResponse(
                "SPY",
                "SPDR S&P 500 ETF Trust",
                new Price(new BigDecimal("50000"), new BigDecimal("33")),
                new LastDayChange(new BigDecimal("1.25"), new BigDecimal("0.75")),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
        );
        var duplicateResponse = new CedearClientResponse(
                "SPY",
                "SPDR S&P 500 ETF Trust",
                new Price(new BigDecimal("51000"), new BigDecimal("34")),
                new LastDayChange(new BigDecimal("9.25"), new BigDecimal("8.75")),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 1)
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(firstResponse, duplicateResponse));

        var result = cedearInsightsService.retrieveCedearsChange(Currency.USD);

        assertEquals(List.of(new CedearChangeResponse(
                "SPY",
                new PercentageChange(1.25, 0.75),
                new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33"))
        )), result);
    }

    @Test
    void shouldDefaultMissingPricesAndChangesToZeroInCedearChanges() {
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var spyResponse = new CedearClientResponse("SPY", "SPDR S&P 500 ETF Trust", null, null, 20L, "RAVA", null);
        var aaplResponse = new CedearClientResponse(
                "AAPL",
                "Apple Inc.",
                new Price(new BigDecimal("20000"), new BigDecimal("14")),
                new LastDayChange(null, new BigDecimal("3.25")),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY", "AAPL"))).thenReturn(List.of(spyResponse, aaplResponse));

        var result = cedearInsightsService.retrieveCedearsChange(Currency.USD);
        var expected = List.of(
                new CedearChangeResponse(
                        "AAPL",
                        new PercentageChange(0.0, 3.25),
                        new CurrentPrice(new BigDecimal("20000"), new BigDecimal("14"))
                ),
                new CedearChangeResponse("SPY", new PercentageChange(0.0, 0.0), new CurrentPrice(null, null))
        );

        assertEquals(expected, result);
    }

    @Test
    void shouldSkipOwnedTickerMissingFromCedearsServiceChanges() {
        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY"))).thenReturn(Collections.emptyList());

        var result = cedearInsightsService.retrieveCedearsChange(Currency.USD);

        assertTrue(result.isEmpty());
        verify(cedearsClientMock).findAllByTickers(Set.of("SPY"));
    }

    @Test
    void shouldCalculateBothCurrencyPercentagesAndSortByTicker() {
        // SPY: qty=20, usd=33 → usdBalance=660.00 (90.41%)
        // AAPL: qty=5, usd=14 → usdBalance=70.00 (9.59%)
        // Total: 730.00
        var spy = TestUtils.cedearEntity();
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 5L, TestUtils.brokerEntity());
        var aaplResponse = new CedearClientResponse(
                "AAPL",
                "Apple Inc.",
                new Price(new BigDecimal("20000"), new BigDecimal("14")),
                new LastDayChange(BigDecimal.ZERO, BigDecimal.ZERO),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0)
        );
        var spyResponse = TestUtils.cedear();

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY", "AAPL"))).thenReturn(List.of(spyResponse, aaplResponse));
        when(portfolioValuationServiceMock.calculateTotalBalances(
                List.of(spy, aapl), Map.of("SPY", spyResponse, "AAPL", aaplResponse)
        )).thenReturn(Map.entry(new BigDecimal("1100000.00"), new BigDecimal("730.00")));

        var result = cedearInsightsService.retrieveAllCedearsInsights();

        assertEquals(2, result.size());
        assertEquals("AAPL", result.getFirst().ticker());
        assertEquals("SPY", result.get(1).ticker());
        assertEquals(new PercentageAllocation(9.09, 9.59), result.getFirst().percentage());
        assertEquals(new PercentageAllocation(90.91, 90.41), result.get(1).percentage());
    }

    @Test
    void shouldReturnEmptyWhenNoOwnedCedearsForTopGainer() {
        when(cedearServiceMock.findAll()).thenReturn(Collections.emptyList());

        var result = cedearInsightsService.findTop24hGainer();

        assertTrue(result.isEmpty());
        verify(cedearServiceMock).findAll();
        verifyNoInteractions(cedearsClientMock);
    }

    @Test
    void shouldReturnTopGainerForOwnedCedears() {
        var arsGainer = new CedearSummaryResponse("SPY", new BigDecimal("50000"), new BigDecimal("1.25"), new BigDecimal("625"));
        var usdGainer = new CedearSummaryResponse("AAPL", new BigDecimal("33"), new BigDecimal("0.75"), new BigDecimal("0.25"));
        var topGainer = new CedearTopGainerResponse(arsGainer, usdGainer);

        when(cedearServiceMock.findAll()).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findTop24hGainer(List.of("SPY"))).thenReturn(topGainer);

        var result = cedearInsightsService.findTop24hGainer();

        assertFalse(result.isEmpty());
        assertEquals(topGainer, result.get());
        verify(cedearServiceMock).findAll();
        verify(cedearsClientMock).findTop24hGainer(List.of("SPY"));
    }

    @Test
    void shouldThrowApiExceptionWhenCedearTickerNotFound() {
        when(cedearServiceMock.findAllByTicker("XYZ")).thenReturn(Collections.emptyList());

        assertThrows(ApiException.class, () -> cedearInsightsService.retrieveCedearDetails("XYZ"));

        verify(cedearServiceMock).findAllByTicker("XYZ");
        verifyNoInteractions(cedearsClientMock);
    }

    @Test
    void shouldReturnCedearDetailsWhenSingleBrokerHoldsCedear() {
        // SPY: qty=20, ars=50000, usd=33 → totalArs=1000000.00, totalUsd=660.00, percentage=100.0
        when(cedearServiceMock.findAllByTicker("SPY")).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());

        var result = cedearInsightsService.retrieveCedearDetails("SPY");

        var expectedCedearInfo = new CedearInfo(
                "SPY",
                "SPDR S&P 500 ETF Trust",
                20L,
                new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33")),
                new PercentageChange(1.25, 0.75)
        );
        var expectedBalances = new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00"));
        var expectedBrokerHolding = new BrokerHolding(
                TestUtils.BROKER_ID,
                "Balanz",
                20L,
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                100.0
        );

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

        var result = cedearInsightsService.retrieveCedearDetails("SPY");

        assertEquals(new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")), result.balance());
        assertEquals(2, result.brokers().size());

        var balanz = result.brokers().stream().filter(b -> b.name().equals("Balanz")).findFirst().orElseThrow();
        var iol = result.brokers().stream().filter(b -> b.name().equals("IOL")).findFirst().orElseThrow();

        assertEquals(10L, balanz.quantity());
        assertEquals(broker1.getId(), balanz.brokerId());
        assertEquals(new Balance(new BigDecimal("500000.00"), new BigDecimal("330.00")), balanz.balance());
        assertEquals(50.0, balanz.percentage());

        assertEquals(10L, iol.quantity());
        assertEquals(broker2.getId(), iol.brokerId());
        assertEquals(new Balance(new BigDecimal("500000.00"), new BigDecimal("330.00")), iol.balance());
        assertEquals(50.0, iol.percentage());
    }

    @Test
    void shouldDefaultNullCurrencyPriceFieldsAndChangesToZeroInCedearDetails() {
        var cedearWithNullPriceFields = new CedearClientResponse(
                "SPY", "SPDR S&P 500 ETF Trust", new Price(null, null), new LastDayChange(null, null), 20L, "RAVA", null
        );
        when(cedearServiceMock.findAllByTicker("SPY")).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findByTicker("SPY")).thenReturn(cedearWithNullPriceFields);

        var result = cedearInsightsService.retrieveCedearDetails("SPY");

        assertEquals(
                new CedearInfo("SPY", "SPDR S&P 500 ETF Trust", 20L, new CurrentPrice(null, null), new PercentageChange(0.0, 0.0)),
                result.cedearInfo()
        );
        assertEquals(new Balance(new BigDecimal("0.00"), new BigDecimal("0.00")), result.balance());
        assertEquals(
                new BrokerHolding(
                        TestUtils.BROKER_ID,
                        "Balanz",
                        20L,
                        new Balance(new BigDecimal("0.00"), new BigDecimal("0.00")),
                        100.0
                ),
                result.brokers().getFirst()
        );
    }

    @Test
    void shouldHandleAbsentPriceAndChangeObjectsInCedearDetails() {
        var cedearWithoutPriceOrChange = new CedearClientResponse("SPY", "SPDR S&P 500 ETF Trust", null, null, 20L, "RAVA", null);
        when(cedearServiceMock.findAllByTicker("SPY")).thenReturn(List.of(TestUtils.cedearEntity()));
        when(cedearsClientMock.findByTicker("SPY")).thenReturn(cedearWithoutPriceOrChange);

        var result = cedearInsightsService.retrieveCedearDetails("SPY");

        assertEquals(new CurrentPrice(null, null), result.cedearInfo().price());
        assertEquals(new PercentageChange(0.0, 0.0), result.cedearInfo().lastDayChange());
        assertEquals(new Balance(new BigDecimal("0.00"), new BigDecimal("0.00")), result.balance());
    }

    private void givenCedearChangesWithCurrencyDependentOrder() {
        var broker = TestUtils.brokerEntity();
        var spy = new CedearEntity(UUID.randomUUID(), "SPY", 1L, broker);
        var aapl = new CedearEntity(UUID.randomUUID(), "AAPL", 1L, broker);
        var msft = new CedearEntity(UUID.randomUUID(), "MSFT", 1L, broker);
        var date = LocalDateTime.of(2025, Month.OCTOBER, 14, 16, 0);
        var spyResponse = new CedearClientResponse(
                "SPY",
                "SPDR S&P 500 ETF Trust",
                new Price(new BigDecimal("50000"), new BigDecimal("33")),
                new LastDayChange(new BigDecimal("5.0"), new BigDecimal("1.0")),
                20L,
                "RAVA",
                date
        );
        var aaplResponse = new CedearClientResponse(
                "AAPL",
                "Apple Inc.",
                new Price(new BigDecimal("20000"), new BigDecimal("14")),
                new LastDayChange(new BigDecimal("1.0"), new BigDecimal("5.0")),
                20L,
                "RAVA",
                date
        );
        var msftResponse = new CedearClientResponse(
                "MSFT",
                "Microsoft Corporation",
                new Price(new BigDecimal("10000"), new BigDecimal("7")),
                new LastDayChange(new BigDecimal("1.0"), new BigDecimal("5.0")),
                20L,
                "RAVA",
                date
        );

        when(cedearServiceMock.findAll()).thenReturn(List.of(spy, aapl, msft));
        when(cedearsClientMock.findAllByTickers(Set.of("SPY", "AAPL", "MSFT")))
                .thenReturn(List.of(spyResponse, aaplResponse, msftResponse));
    }
}
