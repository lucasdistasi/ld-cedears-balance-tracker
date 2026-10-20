package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.repository.CedearRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class CedearService {

    private final CedearRepository cedearRepository;

    public CedearEntity findById(UUID id) {
        log.debug("Retrieving cedear by id {}", id);

        return cedearRepository.findByIdOptional(id)
                .orElseThrow(() -> {
                    var message = String.format("Cedear with id [%s] not found", id);
                    return new NotFoundException(message);
                });
    }

    public Optional<CedearEntity> findByTickerAndBrokerId(String ticker, UUID brokerId) {
        log.debug("Retrieving cedear by ticker {} and broker id {}", ticker, brokerId);

        return cedearRepository.findByTickerAndBrokerId(ticker, brokerId);
    }

    public List<CedearEntity> findAllByTicker(String ticker) {
        log.debug("Retrieving all cedears for ticker {}", ticker);

        return cedearRepository.findAllByTicker(ticker);
    }

    public List<CedearEntity> findAllByBrokerId(UUID brokerId) {
        log.debug("Retrieving all cedears for broker id {}", brokerId);

        return cedearRepository.findAllByBrokerId(brokerId);
    }

    public List<CedearEntity> findAll() {
        log.debug("Retrieving all cedears");

        return cedearRepository.listAll();
    }

    @Transactional
    public void addQuantity(String ticker, Long quantity, UUID brokerId) {
        log.info("Adding quantity {} for {} in broker {}", quantity, ticker, brokerId);

        cedearRepository.upsertQuantity(ticker.toUpperCase(Locale.ROOT), quantity, brokerId);
    }

    /**
     * Atomically decrements a holding's quantity if it has enough units.
     * Returns the number of rows affected (1 = success, 0 = no such holding or insufficient balance).
     */
    @Transactional
    public int subtractQuantityIfEnough(String ticker, Long quantity, UUID brokerId) {
        log.debug("Subtracting {} units from {} in broker {}", quantity, ticker, brokerId);

        return cedearRepository.subtractQuantityIfEnough(ticker.toUpperCase(Locale.ROOT), quantity, brokerId);
    }

    @Transactional
    public void deleteById(UUID id) {
        log.info("Deleting cedear with id {}", id);
        var result = cedearRepository.deleteById(id);

        if (result) {
            log.info("Cedear with id {} deleted", id);
        } else {
            log.info("Cedear with id {} not found", id);
        }
    }
}
