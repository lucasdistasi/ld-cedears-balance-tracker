package com.distasilucas.resource;

import com.distasilucas.resource.api.InsightsResourceAPI;
import com.distasilucas.service.InsightsService;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class InsightsResource implements InsightsResourceAPI {

    private final InsightsService insightsService;

    @Override
    public Response retrieveAllCedearsInsights() {
        var response = insightsService.retrieveAllCedearsInsights();

        return Response.ok(response).build();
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
}
