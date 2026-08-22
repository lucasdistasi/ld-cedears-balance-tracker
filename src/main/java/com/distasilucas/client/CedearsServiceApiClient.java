package com.distasilucas.client;

import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@RegisterRestClient(configKey = "cedears-service-client")
public interface CedearsServiceApiClient {

    @GET
    @Path("/v1/cedears/{ticker}")
    CedearClientResponse findByTicker(@PathParam("ticker") String ticker);

    @GET
    @Path("/v1/cedears")
    List<CedearClientResponse> findAllByTicker(@QueryParam("tickers") Collection<String> tickers);

    @GET
    @Path("/v1/cedears/top-gainer")
    CedearTopGainerResponse findTop24hGainer(@QueryParam("tickers") List<String> tickers);

    @GET
    @Path("/v1/cedears/price")
    Map<String, CedearPriceResponse> retrieveCedearPrices(@QueryParam("tickers") Collection<String> tickers);

    @GET
    @Path("/v1/ccl/mid-price")
    BigDecimal retrieveCclMidPrice(@QueryParam("date") String date);
}
