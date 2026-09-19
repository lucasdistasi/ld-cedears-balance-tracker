package com.distasilucas.service.external;

import com.distasilucas.client.ArsDollarServiceApiClient;
import com.distasilucas.exception.ApiException;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.ClientWebApplicationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static com.distasilucas.constants.Constants.DOLLAR_CCL_CACHE;

@Slf4j
@ApplicationScoped
public class ArsDollarServiceClient {

    private final ArsDollarServiceApiClient arsDollarServiceApiClient;

    @Inject
    public ArsDollarServiceClient(@RestClient ArsDollarServiceApiClient arsDollarServiceApiClient) {
        this.arsDollarServiceApiClient = arsDollarServiceApiClient;
    }

    @CacheResult(cacheName = DOLLAR_CCL_CACHE)
    public BigDecimal findCclMidPriceByDate(LocalDate date) {
        var formattedDate = date.format(DateTimeFormatter.ISO_LOCAL_DATE);
        log.debug("Hitting [ld-ars-dollar-service] to retrieve CCL price for date {}", formattedDate);

        try {
            var response = arsDollarServiceApiClient.retrieveDollarPrice(formattedDate, "CCL");

            if (response == null || response.buyPrice() == null || response.sellPrice() == null) {
                var message = String.format("CCL price not available for date %s", formattedDate);
                throw new ApiException(message, Response.Status.BAD_GATEWAY);
            }

            return calculateMid(response.buyPrice(), response.sellPrice());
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

    private static BigDecimal calculateMid(BigDecimal buyPrice, BigDecimal sellPrice) {
        return buyPrice.add(sellPrice)
                .divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }

    private static Response.Status resolveStatus(Response.Status status) {
        if (status == null) return Response.Status.INTERNAL_SERVER_ERROR;
        if (status.getFamily() == Response.Status.Family.SERVER_ERROR) return Response.Status.BAD_GATEWAY;

        return status;
    }
}
