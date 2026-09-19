package com.distasilucas.client;

import com.distasilucas.model.external.DollarResponse;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "ars-dollar-service-client")
public interface ArsDollarServiceApiClient {

    @GET
    @Path("/v1/dollar/price")
    DollarResponse retrieveDollarPrice(@QueryParam("date") String date, @QueryParam("type") String type);
}
