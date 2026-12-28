package com.distasilucas.resource;

import com.distasilucas.exception.ApiException;
import com.distasilucas.model.Currency;
import com.distasilucas.model.DateRange;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.BrokerSummary;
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
import com.distasilucas.model.response.insights.TopCedearsResponse;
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
    void shouldReturnOkWithCedearsInsightsInBothCurrencies() {
        var expectedResponse = List.of(
                new CedearsInsightsResponse(
                        "SPY",
                        20L,
                        new PercentageAllocation(100.0, 100.0),
                        new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                        new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33")),
                        new PercentageChange(1.25, 0.75),
                        20L,
                        null
                )
        );

        when(cedearInsightsService.retrieveAllCedearsInsights()).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveAllCedearsInsights()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(cedearInsightsService).retrieveAllCedearsInsights();
    }

    @Test
    void shouldReturnNoContentWithEmptyCedearsInsights() {
        when(cedearInsightsService.retrieveAllCedearsInsights()).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveAllCedearsInsights()) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(cedearInsightsService).retrieveAllCedearsInsights();
    }

    @Test
    void shouldReturnOkWithCedearChangesInBothCurrencies() {
        var expectedResponse = List.of(new CedearChangeResponse(
                "SPY",
                new PercentageChange(1.25, 0.75),
                new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33"))
        ));

        when(cedearInsightsService.retrieveCedearsChange(Currency.ARS)).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveCedearsChange(Currency.ARS)) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(cedearInsightsService).retrieveCedearsChange(Currency.ARS);
    }

    @Test
    void shouldReturnNoContentWhenCedearChangesAreEmpty() {
        when(cedearInsightsService.retrieveCedearsChange(Currency.USD)).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveCedearsChange(Currency.USD)) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(cedearInsightsService).retrieveCedearsChange(Currency.USD);
    }

    @Test
    void shouldReturnOkWithBalanceSummary() {
        var expectedResponse = new BalanceSummaryResponse(
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                new NetChange(new BigDecimal("5000.00"), new BigDecimal("3.30")),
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
    void shouldReturnOkWithTopCedearsInBothCurrencies() {
        List<TopCedearResponse> topArs = List.of(
                new TopCedearResponse("SPY", new BigDecimal("1000000.00"), 58.66),
                new TopCedearResponse("QQQ", new BigDecimal("500000.00"), 29.33)
        );
        List<TopCedearResponse> topUsd = List.of(
                new TopCedearResponse("SPY", new BigDecimal("660.00"), 66.67),
                new TopCedearResponse("QQQ", new BigDecimal("330.00"), 33.33)
        );
        var expectedResponse = new TopCedearsResponse(topArs, topUsd);

        when(portfolioInsightsService.retrieveTopCedears()).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveTopCedears()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveTopCedears();
    }

    @Test
    void shouldReturnNoContentWhenTopCedearsIsEmpty() {
        when(portfolioInsightsService.retrieveTopCedears()).thenReturn(
                new TopCedearsResponse(Collections.emptyList(), Collections.emptyList())
        );

        try (Response response = insightsResource.retrieveTopCedears()) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(portfolioInsightsService).retrieveTopCedears();
    }

    @Test
    void shouldReturnOkWithBrokerDistributionInBothCurrencies() {
        var expectedResponse = List.of(
                new BrokerBalanceResponse(
                        "Balanz",
                        new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                        new PercentageAllocation(66.67, 78.57)
                ),
                new BrokerBalanceResponse(
                        "IOL",
                        new Balance(new BigDecimal("500000.00"), new BigDecimal("180.00")),
                        new PercentageAllocation(33.33, 21.43)
                )
        );

        when(portfolioInsightsService.retrieveBrokerBalanceDistribution()).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveBrokerBalanceDistribution()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(portfolioInsightsService).retrieveBrokerBalanceDistribution();
    }

    @Test
    void shouldReturnNoContentWhenBrokerDistributionIsEmpty() {
        when(portfolioInsightsService.retrieveBrokerBalanceDistribution()).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveBrokerBalanceDistribution()) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        }

        verify(portfolioInsightsService).retrieveBrokerBalanceDistribution();
    }

    @Test
    void shouldReturnOkWithBrokerPortfolioInsights() {
        var expectedResponse = new BrokerPortfolioInsightsResponse(
                new BrokerSummary(BROKER_ID, "Balanz"),
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                List.of(new BrokerCedearHolding(
                        "SPY",
                        20L,
                        new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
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
                new CedearInfo("SPY", "SPDR S&P 500 ETF Trust", 20L, new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33")), new PercentageChange(1.25, 0.75)),
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                List.of(new BrokerHolding(
                        BROKER_ID,
                        "Balanz",
                        20L,
                        new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                        100.0
                ))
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
        var entry = new HistoricalBalanceResponse.DateBalanceEntry("2026-04-25", new Balance(new BigDecimal("1200.00"), new BigDecimal("12.00")));
        var expectedResponse = new HistoricalBalanceResponse(
                List.of(entry),
                new HistoricalBalanceResponse.BalanceChange(20.0, 20.0),
                new HistoricalBalanceResponse.PriceDifference(new BigDecimal("200.00"), new BigDecimal("2.00"))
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
