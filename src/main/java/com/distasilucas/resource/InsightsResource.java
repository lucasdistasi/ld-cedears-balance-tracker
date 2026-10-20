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
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class InsightsResource implements InsightsResourceAPI {

    private final CedearInsightsService cedearInsightsService;
    private final PortfolioInsightsService portfolioInsightsService;

    @Override
    public Response retrieveAllCedearsInsights(String currency) {
        var currencyEnum = EnumParser.parse(currency, Currency.class);
        var response = cedearInsightsService.retrieveAllCedearsInsights(currencyEnum);

        return response.isEmpty() ? Response.noContent().build() : Response.ok(response).build();
    }

    @Override
    public Response retrieveCedearsChange(String currency) {
        var currencyEnum = EnumParser.parse(currency, Currency.class);
        var response = cedearInsightsService.retrieveCedearsChange(currencyEnum);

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
    public Response retrieveTopCedears(String currency) {
        var currencyEnum = EnumParser.parse(currency, Currency.class);
        var result = portfolioInsightsService.retrieveTopCedears(currencyEnum);

        return result.isEmpty() ? Response.noContent().build() : Response.ok(result).build();
    }

    @Override
    public Response retrieveCedearDetails(String ticker) {
        var response = cedearInsightsService.retrieveCedearDetails(ticker);

        return Response.ok(response).build();
    }

    @Override
    public Response retrieveBrokerBalanceDistribution(String currency) {
        var currencyEnum = EnumParser.parse(currency, Currency.class);
        var result = portfolioInsightsService.retrieveBrokerBalanceDistribution(currencyEnum);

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
