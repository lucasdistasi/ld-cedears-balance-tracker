package com.distasilucas.resource;

import com.distasilucas.exception.ApiException;
import com.distasilucas.model.Currency;
import com.distasilucas.model.DateRange;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.BrokerResponse;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerBalanceResponse;
import com.distasilucas.model.response.insights.BrokerCedearHolding;
import com.distasilucas.model.response.insights.BrokerHolding;
import com.distasilucas.model.response.insights.BrokerPortfolioInsightsResponse;
import com.distasilucas.model.response.insights.CedearChangeResponse;
import com.distasilucas.model.response.insights.CedearDetailsResponse;
import com.distasilucas.model.response.insights.CedearInfo;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.HistoricalBalanceResponse;
import com.distasilucas.model.response.insights.NetChange;
import com.distasilucas.model.response.insights.PercentageAllocation;
import com.distasilucas.model.response.insights.PercentageChange;
import com.distasilucas.model.response.insights.TopCedearResponse;
import com.distasilucas.service.CedearInsightsService;
import com.distasilucas.service.PortfolioInsightsService;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.distasilucas.service.TestUtils.BROKER_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsightsResourceTest {

    @Mock
    private CedearInsightsService cedearInsightsService;

    @Mock
    private PortfolioInsightsService portfolioInsightsService;

    private InsightsResource insightsResource;

    @BeforeEach
    void setUp() {
        insightsResource = new InsightsResource(cedearInsightsService, portfolioInsightsService);
    }

    @Test
    void shouldReturnOkWithCedearsInsightsWithCurrencyARS() {
        var expectedResponse = List.of(
                new CedearsInsightsResponse(
                        "SPY",
                        20L,
                        100.0,
                        new Balance("1000000.00", "660.00"),
                        new CurrentPrice("50000", "33"),
                        new PercentageChange(1.25, 0.75),
                        20L,
                        null
                )
        );

        when(cedearInsightsService.retrieveAllCedearsInsights(Currency.ARS)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveAllCedearsInsights("ARS")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(cedearInsightsService).retrieveAllCedearsInsights(Currency.ARS);
    }

    @Test
    void shouldReturnNoContentWithEmptyCedearsInsightsWithCurrencyARS() {
        when(cedearInsightsService.retrieveAllCedearsInsights(Currency.ARS)).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveAllCedearsInsights("ARS")) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(cedearInsightsService).retrieveAllCedearsInsights(Currency.ARS);
    }

    @Test
    void shouldReturnOkWithCedearsInsightsWithCurrencyUSD() {
        var expectedResponse = List.of(
                new CedearsInsightsResponse(
                        "SPY",
                        20L,
                        90.41,
                        new Balance("1000000.00", "660.00"),
                        new CurrentPrice("50000", "33"),
                        new PercentageChange(1.25, 0.75),
                        20L,
                        null
                )
        );

        when(cedearInsightsService.retrieveAllCedearsInsights(Currency.USD)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveAllCedearsInsights("USD")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(cedearInsightsService).retrieveAllCedearsInsights(Currency.USD);
    }

    @Test
    void shouldReturnNoContentWithEmptyCedearsInsightsWithCurrencyUSD() {
        when(cedearInsightsService.retrieveAllCedearsInsights(Currency.USD)).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveAllCedearsInsights("USD")) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(cedearInsightsService).retrieveAllCedearsInsights(Currency.USD);
    }

    @Test
    void shouldThrowApiExceptionWhenCurrencyIsInvalidForAllCedears() {
        var exception = assertThrows(ApiException.class, () -> insightsResource.retrieveAllCedearsInsights("GBP"));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertEquals("Invalid request parameter", exception.getDetail());
    }

    @Test
    void shouldReturnOkWithCedearChangesWhenCurrencyIsUSD() {
        var expectedResponse = List.of(new CedearChangeResponse("SPY", 0.75, "33"));

        when(cedearInsightsService.retrieveCedearsChange(Currency.USD)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveCedearsChange("USD")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(cedearInsightsService).retrieveCedearsChange(Currency.USD);
    }

    @Test
    void shouldReturnOkWithCedearChangesWhenCurrencyIsARS() {
        var expectedResponse = List.of(new CedearChangeResponse("SPY", 1.25, "50000"));

        when(cedearInsightsService.retrieveCedearsChange(Currency.ARS)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveCedearsChange("ARS")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(cedearInsightsService).retrieveCedearsChange(Currency.ARS);
    }

    @Test
    void shouldReturnNoContentWhenCedearChangesAreEmpty() {
        when(cedearInsightsService.retrieveCedearsChange(Currency.USD)).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveCedearsChange("USD")) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(cedearInsightsService).retrieveCedearsChange(Currency.USD);
    }

    @Test
    void shouldThrowApiExceptionWhenCurrencyIsInvalidForCedearChanges() {
        var exception = assertThrows(ApiException.class, () -> insightsResource.retrieveCedearsChange("usd"));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertEquals("Invalid request parameter", exception.getDetail());
    }

    @Test
    void shouldReturnOkWithBalanceSummary() {
        var expectedResponse = new BalanceSummaryResponse(
                new Balance("1000000.00", "660.00"),
                new NetChange("5000.00", "3.30"),
                new PercentageChange(1.25, 0.75)
        );

        when(portfolioInsightsService.retrieveBalanceSummary()).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveBalanceSummary()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveBalanceSummary();
    }

    @Test
    void shouldReturnOkWithTop24hGainerWhenGainerIsPresent() {
        var expectedResponse = new CedearTopGainerResponse(
                new CedearSummaryResponse("SPY", new BigDecimal("50000"), new BigDecimal("1.25"), new BigDecimal("625")),
                new CedearSummaryResponse("SPY", new BigDecimal("33"), new BigDecimal("0.75"), new BigDecimal("0.25"))
        );

        when(cedearInsightsService.findTop24hGainer()).thenReturn(Optional.of(expectedResponse));

        try (Response response = insightsResource.findTop24hGainer()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(cedearInsightsService).findTop24hGainer();
    }

    @Test
    void shouldReturnNoContentWhenNoTop24hGainerFound() {
        when(cedearInsightsService.findTop24hGainer()).thenReturn(Optional.empty());

        try (Response response = insightsResource.findTop24hGainer()) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(cedearInsightsService).findTop24hGainer();
    }

    @Test
    void shouldReturnOkWithTopCedearsWhenCurrencyIsARS() {
        var expectedResponse = List.of(
                new TopCedearResponse("SPY", "1000000.00", 58.66),
                new TopCedearResponse("QQQ", "500000.00", 29.33)
        );

        when(portfolioInsightsService.retrieveTopCedears(Currency.ARS)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveTopCedears("ARS")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveTopCedears(Currency.ARS);
    }

    @Test
    void shouldReturnOkWithTopCedearsWhenCurrencyIsUSD() {
        var expectedResponse = List.of(
                new TopCedearResponse("SPY", "660.00", 58.66),
                new TopCedearResponse("QQQ", "330.00", 29.33)
        );

        when(portfolioInsightsService.retrieveTopCedears(Currency.USD)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveTopCedears("USD")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveTopCedears(Currency.USD);
    }

    @Test
    void shouldReturnNoContentWhenTopCedearsIsEmpty() {
        when(portfolioInsightsService.retrieveTopCedears(Currency.ARS)).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveTopCedears("ARS")) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(portfolioInsightsService).retrieveTopCedears(Currency.ARS);
    }

    @Test
    void shouldThrowApiExceptionWhenCurrencyIsInvalid() {
        var exception = assertThrows(ApiException.class, () -> insightsResource.retrieveTopCedears("GBP"));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertEquals("Invalid request parameter", exception.getDetail());
    }

    @Test
    void shouldReturnOkWithBrokerDistributionWhenCurrencyIsARS() {
        var expectedResponse = List.of(
                new BrokerBalanceResponse("Balanz", "1000000.00", 66.67),
                new BrokerBalanceResponse("IOL", "500000.00", 33.33)
        );

        when(portfolioInsightsService.retrieveBrokerBalanceDistribution(Currency.ARS)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveBrokerBalanceDistribution("ARS")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveBrokerBalanceDistribution(Currency.ARS);
    }

    @Test
    void shouldReturnOkWithBrokerDistributionWhenCurrencyIsUSD() {
        var expectedResponse = List.of(
                new BrokerBalanceResponse("Balanz", "660.00", 78.57),
                new BrokerBalanceResponse("IOL", "180.00", 21.43)
        );

        when(portfolioInsightsService.retrieveBrokerBalanceDistribution(Currency.USD)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveBrokerBalanceDistribution("USD")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveBrokerBalanceDistribution(Currency.USD);
    }

    @Test
    void shouldReturnNoContentWhenBrokerDistributionIsEmpty() {
        when(portfolioInsightsService.retrieveBrokerBalanceDistribution(Currency.ARS)).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveBrokerBalanceDistribution("ARS")) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(portfolioInsightsService).retrieveBrokerBalanceDistribution(Currency.ARS);
    }

    @Test
    void shouldThrowApiExceptionWhenCurrencyIsInvalidForBrokerDistribution() {
        var exception = assertThrows(ApiException.class, () -> insightsResource.retrieveBrokerBalanceDistribution("GBP"));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertEquals("Invalid request parameter", exception.getDetail());
    }

    @Test
    void shouldReturnOkWithBrokerPortfolioInsights() {
        var expectedResponse = new BrokerPortfolioInsightsResponse(
                new BrokerResponse(BROKER_ID, "Balanz"),
                new Balance("1000000.00", "660.00"),
                List.of(new BrokerCedearHolding(
                        "SPY",
                        20L,
                        new Balance("1000000.00", "660.00"),
                        new PercentageAllocation(100.0, 100.0)
                ))
        );
        when(portfolioInsightsService.retrieveBrokerPortfolioInsights(BROKER_ID)).thenReturn(Optional.of(expectedResponse));

        try (Response response = insightsResource.retrieveBrokerPortfolioInsights(BROKER_ID.toString())) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveBrokerPortfolioInsights(BROKER_ID);
    }

    @Test
    void shouldReturnNoContentWhenBrokerHasNoCedears() {
        when(portfolioInsightsService.retrieveBrokerPortfolioInsights(BROKER_ID)).thenReturn(Optional.empty());

        try (Response response = insightsResource.retrieveBrokerPortfolioInsights(BROKER_ID.toString())) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(portfolioInsightsService).retrieveBrokerPortfolioInsights(BROKER_ID);
    }

    @Test
    void shouldReturnOkWithCedearDetails() {
        var expectedResponse = new CedearDetailsResponse(
                new CedearInfo("SPY", "SPDR S&P 500 ETF Trust", 20L, new CurrentPrice("50000", "33"), new PercentageChange(1.25, 0.75)),
                new Balance("1000000.00", "660.00"),
                List.of(new BrokerHolding("Balanz", 20L, new Balance("1000000.00", "660.00"), 100.0))
        );

        when(cedearInsightsService.retrieveCedearDetails("SPY")).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveCedearDetails("SPY")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(cedearInsightsService).retrieveCedearDetails("SPY");
    }

    @Test
    void shouldReturnOkWithHistoricalBalances() {
        var entry = new HistoricalBalanceResponse.DateBalanceEntry("2026-04-25", new Balance("1200.00", "12.00"));
        var expectedResponse = new HistoricalBalanceResponse(
                List.of(entry),
                new HistoricalBalanceResponse.BalanceChange(20.0, 20.0),
                new HistoricalBalanceResponse.PriceDifference("200.00", "2.00")
        );

        when(portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK)).thenReturn(Optional.of(expectedResponse));

        try (Response response = insightsResource.retrieveHistoricalBalances("ONE_WEEK")) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveHistoricalBalances(DateRange.ONE_WEEK);
    }

    @Test
    void shouldReturnNoContentWhenHistoricalBalancesIsEmpty() {
        when(portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK)).thenReturn(Optional.empty());

        try (Response response = insightsResource.retrieveHistoricalBalances("ONE_WEEK")) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(portfolioInsightsService).retrieveHistoricalBalances(DateRange.ONE_WEEK);
    }

    @Test
    void shouldThrowApiExceptionWhenDateRangeIsInvalid() {
        var exception = assertThrows(ApiException.class, () -> insightsResource.retrieveHistoricalBalances("INVALID"));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertEquals("Invalid request parameter", exception.getDetail());
    }
}
