package com.distasilucas.service.external;

import com.distasilucas.client.CedearsServiceApiClient;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.external.Cedear;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.List;

import static com.distasilucas.constants.Constants.CEDEAR_NOT_FOUND;
import static jakarta.ws.rs.core.Response.Status.NOT_FOUND;

@Slf4j
@ApplicationScoped
public class CedearsServiceClient {

    private final CedearsServiceApiClient cedearsServiceApiClient;

    @Inject
    public CedearsServiceClient(@RestClient CedearsServiceApiClient cedearsServiceApiClient) {
        this.cedearsServiceApiClient = cedearsServiceApiClient;
    }

    public Cedear findByTicker(String ticker) {
        log.info("Hitting [ld-cedears-service] to retrieve cedear with ticker {}", ticker);

        Cedear cedear = cedearsServiceApiClient.findById(ticker);

        if (cedear == null) {
            var message = String.format(CEDEAR_NOT_FOUND, ticker);
            throw new ApiException(message, NOT_FOUND);
        }

        return cedear;
    }

    public List<Cedear> findAllByTickers(List<String> tickers) {
        log.info("Hitting [ld-cedears-service] to retrieve cedears with tickers {}", tickers);

        return cedearsServiceApiClient.findAll(tickers);
    }
}
