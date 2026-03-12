package com.distasilucas.resource;

import com.distasilucas.service.InsightsService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Path("/api/v1/insights")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InsightsResource {

    private final InsightsService insightsService;

    @Inject
    public InsightsResource(InsightsService insightsService) {
        this.insightsService = insightsService;
    }

    @GET
    @Path("/cedears")
    public Response retrieveAllCedearsInsights() {
        var response = insightsService.retrieveAllCedearsInsights();

        return Response.ok(response).build();
    }
}
