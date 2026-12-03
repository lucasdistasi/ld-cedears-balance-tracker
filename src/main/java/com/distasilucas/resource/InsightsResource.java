package com.distasilucas.resource;

import com.distasilucas.model.Currency;
import com.distasilucas.model.DateRange;
import com.distasilucas.resource.api.InsightsResourceAPI;
import com.distasilucas.service.CedearInsightsService;
import com.distasilucas.service.PortfolioInsightsService;
import com.distasilucas.util.EnumParser;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class InsightsResource implements InsightsResourceAPI {

    private final CedearInsightsService cedearInsightsService;
    private final PortfolioInsightsService portfolioInsightsService;

    @Override
    public Response retrieveAllCedearsInsights() {
        var response = cedearInsightsService.retrieveAllCedearsInsights();

        return response.isEmpty() ? Response.noContent().build() : Response.ok(response).build();
    }

    @Override
    public Response retrieveCedearsChange(Currency currency) {
        var response = cedearInsightsService.retrieveCedearsChange(currency);

        return response.isEmpty() ? Response.noContent().build() : Response.ok(response).build();
    }

    @Override
    public Response retrieveBalanceSummary() {
        var response = portfolioInsightsService.retrieveBalanceSummary();

        return Response.ok(response).build();
    }

    @Override
    public Response findTop24hGainer() {
        return cedearInsightsService.findTop24hGainer()
                .map(gainer -> Response.ok(gainer).build())
                .orElse(Response.noContent().build());
    }

    @Override
    public Response retrieveTopCedears() {
        var result = portfolioInsightsService.retrieveTopCedears();

        return result.ars().isEmpty() && result.usd().isEmpty()
                ? Response.noContent().build()
                : Response.ok(result).build();
    }

    @Override
    public Response retrieveCedearDetails(String ticker) {
        var response = cedearInsightsService.retrieveCedearDetails(ticker);

        return Response.ok(response).build();
    }

    @Override
    public Response retrieveBrokerBalanceDistribution() {
        var result = portfolioInsightsService.retrieveBrokerBalanceDistribution();

        return result.isEmpty() ? Response.noContent().build() : Response.ok(result).build();
    }

    @Override
    public Response retrieveBrokerPortfolioInsights(String brokerId) {
        return portfolioInsightsService.retrieveBrokerPortfolioInsights(UUID.fromString(brokerId))
                .map(response -> Response.ok(response).build())
                .orElse(Response.noContent().build());
    }

    @Override
    public Response retrieveHistoricalBalances(String dateRange) {
        var range = EnumParser.parse(dateRange, DateRange.class);

        return portfolioInsightsService.retrieveHistoricalBalances(range)
                .map(response -> Response.ok(response).build())
                .orElse(Response.noContent().build());
    }
}
