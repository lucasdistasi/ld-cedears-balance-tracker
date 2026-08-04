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
import java.util.Optional;
import java.util.UUID;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class CedearService {

    private final CedearRepository cedearRepository;

    public CedearEntity findById(UUID id) {
        log.info("Retrieving cedear by id {}", id);

        return cedearRepository.findByIdOptional(id)
                .orElseThrow(() -> {
                    var message = String.format("Cedear with id [%s] not found", id);
                    return new NotFoundException(message);
                });
    }

    public Optional<CedearEntity> findByTickerAndBrokerId(String ticker, UUID brokerId) {
        log.info("Retrieving cedear by ticker {} and broker id {}", ticker, brokerId);

        return cedearRepository.findByTickerAndBrokerId(ticker, brokerId);
    }

    public List<CedearEntity> findAllByTicker(String ticker) {
        log.info("Retrieving all cedears for ticker {}", ticker);

        return cedearRepository.findAllByTicker(ticker);
    }

    public List<CedearEntity> findAll() {
        log.info("Retrieving all cedears");

        return cedearRepository.listAll();
    }

    @Transactional
    public void save(CedearEntity cedearEntity) {
        log.info("Saving cedear {}", cedearEntity);

        cedearRepository.persist(cedearEntity);
    }

    @Transactional
    public void addQuantity(String ticker, Long quantity, UUID brokerId) {
        log.info("Adding quantity {} for {} in broker {}", quantity, ticker, brokerId);

        cedearRepository.upsertQuantity(ticker, quantity, brokerId);
    }

    @Transactional
    public void updateQuantity(CedearEntity cedearEntity) {
        var id = cedearEntity.getId();
        var newQuantity = cedearEntity.getQuantity();
        log.info("Updating quantity for {} to {} in {}", cedearEntity.getTicker(), newQuantity, cedearEntity.getBroker().getName());

        cedearRepository.updateQuantity(id, newQuantity);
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
