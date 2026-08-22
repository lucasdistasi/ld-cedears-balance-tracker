package com.distasilucas.service.external;

import com.distasilucas.client.CedearsServiceApiClient;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.ClientWebApplicationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static com.distasilucas.constants.Constants.CCL_MID_PRICE_CACHE;
import static com.distasilucas.constants.Constants.CEDEAR_CLIENT_TICKER_CACHE;
import static com.distasilucas.constants.Constants.CEDEAR_NOT_FOUND;

@Slf4j
@ApplicationScoped
public class CedearsServiceClient {

    private final CedearsServiceApiClient cedearsServiceApiClient;

    @Inject
    public CedearsServiceClient(@RestClient CedearsServiceApiClient cedearsServiceApiClient) {
        this.cedearsServiceApiClient = cedearsServiceApiClient;
    }

    @CacheResult(cacheName = CEDEAR_CLIENT_TICKER_CACHE)
    public CedearClientResponse findByTicker(String ticker) {
        log.debug("Hitting [ld-cedears-service] to retrieve cedear with ticker {}", ticker);

        try {
            return cedearsServiceApiClient.findByTicker(ticker);
        } catch (ClientWebApplicationException ex) {
            var statusCode = ex.getResponse().getStatus();
            var status = Response.Status.fromStatusCode(statusCode);
            var resolvedStatus = resolveStatus(status);
            var message = statusCode == 404 ? String.format(CEDEAR_NOT_FOUND, ticker) : "Unable to retrieve cedear";

            throw new ApiException(message, resolvedStatus, ex);
        } catch (ProcessingException ex) {
            throw new ApiException("Unable to retrieve cedear", Response.Status.BAD_GATEWAY, ex);
        } catch (Exception ex) {
            throw new ApiException("Unable to retrieve cedear", Response.Status.INTERNAL_SERVER_ERROR, ex);
        }
    }

    public List<CedearClientResponse> findAllByTickers(Collection<String> tickers) {
        log.debug("Hitting [ld-cedears-service] to retrieve cedears with tickers {}", tickers);

        try {
            return cedearsServiceApiClient.findAllByTicker(tickers);
        } catch (ClientWebApplicationException ex) {
            var statusCode = ex.getResponse().getStatus();
            var status = Response.Status.fromStatusCode(statusCode);
            var resolvedStatus = resolveStatus(status);

            throw new ApiException("Unable to retrieve cedears", resolvedStatus, ex);
        } catch (ProcessingException ex) {
            throw new ApiException("Unable to retrieve cedears", Response.Status.BAD_GATEWAY, ex);
        } catch (Exception ex) {
            throw new ApiException("Unable to retrieve cedears", Response.Status.INTERNAL_SERVER_ERROR, ex);
        }
    }

    public CedearTopGainerResponse findTop24hGainer(List<String> tickers) {
        log.debug("Hitting [ld-cedears-service] to retrieve top 24h gainer for tickers {}", tickers);

        try {
            return cedearsServiceApiClient.findTop24hGainer(tickers);
        } catch (ClientWebApplicationException ex) {
            var statusCode = ex.getResponse().getStatus();
            var status = Response.Status.fromStatusCode(statusCode);
            var resolvedStatus = resolveStatus(status);

            throw new ApiException("Unable to retrieve top 24h gainer", resolvedStatus, ex);
        } catch (ProcessingException ex) {
            throw new ApiException("Unable to retrieve top 24h gainer", Response.Status.BAD_GATEWAY, ex);
        } catch (Exception ex) {
            throw new ApiException("Unable to retrieve top 24h gainer", Response.Status.INTERNAL_SERVER_ERROR, ex);
        }
    }

    public Map<String, CedearPriceResponse> retrieveCedearPrices(Collection<String> tickers) {
        log.debug("Hitting [ld-cedears-service] to retrieve cedear prices for tickers {}", tickers);

        try {
            var prices = cedearsServiceApiClient.retrieveCedearPrices(tickers);

            if (prices == null || prices.isEmpty()) {
                throw new ApiException("No prices found for provided tickers", Response.Status.NOT_FOUND);
            }

            return prices;
        } catch (ApiException ex) {
            throw ex;
        } catch (ClientWebApplicationException ex) {
            var statusCode = ex.getResponse().getStatus();
            var status = Response.Status.fromStatusCode(statusCode);
            var resolvedStatus = resolveStatus(status);

            throw new ApiException("Unable to retrieve cedear prices", resolvedStatus, ex);
        } catch (ProcessingException ex) {
            throw new ApiException("Unable to retrieve cedear prices", Response.Status.BAD_GATEWAY, ex);
        } catch (Exception ex) {
            throw new ApiException("Unable to retrieve cedear prices", Response.Status.INTERNAL_SERVER_ERROR, ex);
        }
    }

    @CacheResult(cacheName = CCL_MID_PRICE_CACHE)
    public BigDecimal findCclMidPriceByDate(LocalDate date) {
        var formattedDate = date.format(DateTimeFormatter.ISO_LOCAL_DATE);
        log.debug("Hitting [ld-cedears-service] to retrieve CCL mid price for date {}", formattedDate);

        try {
            var ccl = cedearsServiceApiClient.retrieveCclMidPrice(formattedDate);

            if (ccl == null || ccl.signum() <= 0) {
                var message = String.format("CCL price not available for date %s", formattedDate);
                throw new ApiException(message, Response.Status.BAD_GATEWAY);
            }

            return ccl;
        } catch (ApiException ex) {
            throw ex;
        } catch (ClientWebApplicationException ex) {
            var statusCode = ex.getResponse().getStatus();
            var status = Response.Status.fromStatusCode(statusCode);
            var resolvedStatus = resolveStatus(status);
            var message = statusCode == 404
                    ? "CCL price not found for date " + formattedDate
                    : "Unable to retrieve CCL price";

            throw new ApiException(message, resolvedStatus, ex);
        } catch (ProcessingException ex) {
            throw new ApiException("Unable to retrieve CCL price", Response.Status.BAD_GATEWAY, ex);
        } catch (Exception ex) {
            throw new ApiException("Unable to retrieve CCL price", Response.Status.INTERNAL_SERVER_ERROR, ex);
        }
    }

    private static Response.Status resolveStatus(Response.Status status) {
        if (status == null) return Response.Status.INTERNAL_SERVER_ERROR;
        if (status.getFamily() == Response.Status.Family.SERVER_ERROR) return Response.Status.BAD_GATEWAY;

        return status;
    }
}
