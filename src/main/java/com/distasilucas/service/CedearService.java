package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.repository.CedearRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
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
        return cedearRepository.findByTickerAndBrokerId(ticker, brokerId);
    }

    public List<CedearEntity> findAll() {
        log.info("Retrieving all cedears");

        return cedearRepository.listAll();
    }

    public void save(CedearEntity cedearEntity) {
        cedearRepository.persist(cedearEntity);
    }

    public void updateQuantity(CedearEntity cedearEntity) {
        var id = cedearEntity.getId();
        var newQuantity = cedearEntity.getQuantity();
        log.info("Updating quantity to {} for {} in {}", newQuantity, cedearEntity.getTicker(), cedearEntity.getBroker().getName());

        cedearRepository.updateQuantity(id, newQuantity);
    }

    public void deleteById(UUID id) {
        log.info("Deleting cedear with id {}", id);
        var result = cedearRepository.deleteById(id);

        if (result) {
            log.info("Cedear with id {} deleted", id);
        } else {
            log.warn("Cedear with id {} not found", id);
        }
    }
}
