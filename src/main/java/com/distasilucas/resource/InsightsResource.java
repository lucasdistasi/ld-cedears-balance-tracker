package com.distasilucas.resource;

import com.distasilucas.exception.ApiException;
import com.distasilucas.model.Currency;
import com.distasilucas.model.DateRange;
import com.distasilucas.resource.api.InsightsResourceAPI;
import com.distasilucas.service.InsightsService;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class InsightsResource implements InsightsResourceAPI {

    private final InsightsService insightsService;

    @Override
    public Response retrieveAllCedearsInsights() {
        var response = insightsService.retrieveAllCedearsInsights();

        return response.isEmpty() ? Response.noContent().build() : Response.ok(response).build();
    }

    @Override
    public Response retrieveBalanceSummary() {
        var response = insightsService.retrieveBalanceSummary();

        return Response.ok(response).build();
    }

    @Override
    public Response findTop24hGainer() {
        return insightsService.findTop24hGainer()
                .map(gainer -> Response.ok(gainer).build())
                .orElse(Response.noContent().build());
    }

    @Override
    public Response retrieveTopCedears(String currency) {
        var currencyEnum = getCurrency(currency);
        var result = insightsService.retrieveTopCedears(currencyEnum);

        return result.isEmpty() ? Response.noContent().build() : Response.ok(result).build();
    }

    @Override
    public Response retrieveCedearDetails(String ticker) {
        var response = insightsService.retrieveCedearDetails(ticker);

        return Response.ok(response).build();
    }

    @Override
    public Response retrieveHistoricalBalances(String dateRange) {
        var range = getDateRange(dateRange);

        return insightsService.retrieveHistoricalBalances(range)
                .map(response -> Response.ok(response).build())
                .orElse(Response.noContent().build());
    }

    private Currency getCurrency(String currency) {
        try {
            return Currency.valueOf(currency);
        } catch (IllegalArgumentException _) {
            var allowed = Arrays.stream(Currency.values())
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));
            throw new ApiException(
                    "Invalid currency value '%s'. Allowed values: [%s]".formatted(currency, allowed),
                    "Invalid request parameter",
                    Response.Status.BAD_REQUEST
            );
        }
    }

    private DateRange getDateRange(String dateRange) {
        try {
            return DateRange.valueOf(dateRange);
        } catch (IllegalArgumentException _) {
            var allowed = Arrays.stream(DateRange.values())
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));
            throw new ApiException(
                    "Invalid dateRange value '%s'. Allowed values: [%s]".formatted(dateRange, allowed),
                    "Invalid request parameter",
                    Response.Status.BAD_REQUEST
            );
        }
    }
}
