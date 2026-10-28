package com.distasilucas.client;

import com.distasilucas.model.external.CedearCurrentPriceRequest;
import com.distasilucas.model.external.HistoricalCedearSummaryResponse;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.Map;

@RegisterRestClient(configKey = "transaction-service-client")
public interface TransactionServiceApiClient {

    /**
     * Retrieves average buy/sell prices and realized/unrealized PnL for CEDEARs.
     *
     * <p>The request is a JSON object keyed by CEDEAR ticker. Each value provides that
     * ticker's current per-unit price in ARS and USD. The response is also keyed by
     * CEDEAR ticker; tickers with no stored transactions are omitted. If no summaries
     * are available, the service responds with HTTP 204 and no response body.</p>
     *
     * @param cedearsCurrentPrices current per-unit prices, keyed by CEDEAR ticker
     * @return historical summary for each ticker with stored transactions, keyed by ticker
     */
    @POST
    @Path("/v1/cedear-transactions/metrics/historical-summary")
    Map<String, HistoricalCedearSummaryResponse> retrieveHistoricalSummary(
            Map<String, CedearCurrentPriceRequest> cedearsCurrentPrices
    );
}
