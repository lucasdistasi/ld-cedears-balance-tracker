package com.distasilucas.service.external;

import com.distasilucas.client.CedearsServiceApiClient;
import com.distasilucas.model.external.Cedear;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.Collection;
import java.util.List;

import static com.distasilucas.constants.Constants.CEDEAR_NOT_FOUND;

@Slf4j
@ApplicationScoped
public class CedearsServiceClient {

    private final CedearsServiceApiClient cedearsServiceApiClient;

    @Inject
    public CedearsServiceClient(@RestClient CedearsServiceApiClient cedearsServiceApiClient) {
        this.cedearsServiceApiClient = cedearsServiceApiClient;
    }

    @CacheResult(cacheName = "cedear-client-ticker-cache")
    public Cedear findByTicker(String ticker) {
        log.info("Hitting [ld-cedears-service] to retrieve cedear with ticker {}", ticker);

        Cedear cedear = cedearsServiceApiClient.findById(ticker);

        if (cedear == null) {
            var message = String.format(CEDEAR_NOT_FOUND, ticker);
            throw new NotFoundException(message);
        }

        return cedear;
    }

    public List<Cedear> findAllByTickers(Collection<String> tickers) {
        log.info("Hitting [ld-cedears-service] to retrieve cedears with tickers {}", tickers);

        return cedearsServiceApiClient.findAll(tickers);
    }
}
