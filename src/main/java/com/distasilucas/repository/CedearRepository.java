package com.distasilucas.repository;

import com.distasilucas.entity.CedearEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class CedearRepository implements PanacheRepositoryBase<CedearEntity, UUID> {

    public List<CedearEntity> findAllByTicker(String ticker) {
        return find("upper(ticker) = upper(?1)", ticker).list();
    }

    public Optional<CedearEntity> findByTickerAndBrokerId(String ticker, UUID brokerId) {
        return find("upper(ticker) = upper(?1) and broker.id = ?2", ticker, brokerId)
                .withLock(LockModeType.PESSIMISTIC_WRITE)
                .firstResultOptional();
    }

    /**
     * Adds a holding atomically, creating the row when it does not exist.
     * The unique ticker/broker key is the conflict target, so concurrent
     * first-time buys are serialized by PostgreSQL rather than racing inserts.
     */
    public void upsertQuantity(String ticker, Long quantity, UUID brokerId) {
        getEntityManager().createNativeQuery("""
                INSERT INTO cedears (id, ticker, quantity, broker_id)
                VALUES (:id, :ticker, :quantity, :brokerId)
                ON CONFLICT (ticker, broker_id)
                DO UPDATE SET quantity = cedears.quantity + EXCLUDED.quantity
                """)
                .setParameter("id", UUID.randomUUID())
                .setParameter("ticker", ticker)
                .setParameter("quantity", quantity)
                .setParameter("brokerId", brokerId)
                .executeUpdate();
    }

    public void updateQuantity(UUID id, Long newQuantity) {
        var result = update("quantity = ?1 where id = ?2", newQuantity, id);

        if (result == 0) {
            var message = String.format("Unable to update CedearEntity with id %d", id);
            throw new EntityNotFoundException(message);
        }
    }
}
