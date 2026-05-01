package com.distasilucas.client;

import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Path("/api/v1/cedears")
@RegisterRestClient(configKey = "cedears-service-client")
public interface CedearsServiceApiClient {

    @GET
    @Path("/{id}")
    CedearClientResponse findById(@PathParam("id") String id);

    @GET
    List<CedearClientResponse> findAll(@QueryParam("ids") Collection<String> ids);

    @GET
    @Path(("/top-gainer"))
    CedearTopGainerResponse findTop24hGainer(@QueryParam("ids") List<String> ids);

    @GET
    @Path("/price")
    Map<String, CedearPriceResponse> retrieveCedearPrices(@QueryParam("ids") Collection<String> ids);
}
