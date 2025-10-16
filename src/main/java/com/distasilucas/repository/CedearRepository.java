package com.distasilucas.repository;

import com.distasilucas.entity.CedearEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;

import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class CedearRepository implements PanacheRepositoryBase<CedearEntity, UUID> {

    public Optional<CedearEntity> findByTickerAndBrokerId(String ticker, UUID brokerId) {
        return find("upper(ticker) = upper(?1) and broker.id = ?2", ticker, brokerId)
                .firstResultOptional();
    }

    public Optional<CedearEntity> findOptionalByTicker(String ticker) {
        return find("ticker", ticker).firstResultOptional();
    }

    public void updateQuantity(UUID id, Long newQuantity) {
        var result = update("quantity = ?1 where id = ?2", newQuantity, id);

        if (result == 0) {
            var message = String.format("Unable to update CedearEntity with id %d", id);
            throw new EntityNotFoundException(message);
        }
    }
}
