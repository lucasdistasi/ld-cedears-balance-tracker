package com.distasilucas.service.external;

import com.distasilucas.client.TransactionServiceApiClient;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.external.CedearCurrentPriceRequest;
import com.distasilucas.model.external.HistoricalCedearSummaryResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.ClientWebApplicationException;

import java.util.Collections;
import java.util.Map;

import static com.distasilucas.constants.Constants.TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE;

@Slf4j
@ApplicationScoped
public class TransactionServiceClient {

    private final TransactionServiceApiClient transactionServiceApiClient;

    @Inject
    public TransactionServiceClient(@RestClient TransactionServiceApiClient transactionServiceApiClient) {
        this.transactionServiceApiClient = transactionServiceApiClient;
    }

    /**
     * Retrieves historical CEDEAR summaries from the transaction service.
     *
     * @param cedearsCurrentPrices current per-unit ARS and USD prices keyed by CEDEAR ticker
     * @return an empty map when the input is null or empty; otherwise, historical summaries
     *         keyed by CEDEAR ticker, or {@code null} when the transaction service responds
     *         with HTTP 204 and no content
     * @throws ApiException if the transaction service request fails
     */
    public Map<String, HistoricalCedearSummaryResponse> retrieveHistoricalSummary(
            Map<String, CedearCurrentPriceRequest> cedearsCurrentPrices
    ) {
        if (cedearsCurrentPrices == null || cedearsCurrentPrices.isEmpty()) {
            return Collections.emptyMap();
        }

        var tickers = cedearsCurrentPrices.keySet();
        log.debug("Hitting [ld-transaction-service] to retrieve historical CEDEAR summaries for tickers {}", tickers);

        try {
            return transactionServiceApiClient.retrieveHistoricalSummary(cedearsCurrentPrices);
        } catch (ClientWebApplicationException ex) {
            var statusCode = ex.getResponse().getStatus();
            var status = Response.Status.fromStatusCode(statusCode);
            var resolvedStatus = resolveStatus(status);

            throw new ApiException(TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE, resolvedStatus, ex);
        } catch (ProcessingException ex) {
            throw new ApiException(
                    TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE,
                    Response.Status.BAD_GATEWAY,
                    ex
            );
        } catch (Exception ex) {
            throw new ApiException(
                    TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE,
                    Response.Status.INTERNAL_SERVER_ERROR,
                    ex
            );
        }
    }

    private static Response.Status resolveStatus(Response.Status status) {
        if (status == null) return Response.Status.INTERNAL_SERVER_ERROR;
        if (status.getFamily() == Response.Status.Family.SERVER_ERROR) return Response.Status.BAD_GATEWAY;

        return status;
    }
}
