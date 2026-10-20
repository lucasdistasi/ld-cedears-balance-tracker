package com.distasilucas.repository;

import com.distasilucas.entity.CedearEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class CedearRepository implements PanacheRepositoryBase<CedearEntity, UUID> {

    public List<CedearEntity> findAllByTicker(String ticker) {
        return find("upper(ticker) = upper(?1)", ticker).list();
    }

    public List<CedearEntity> findAllByBrokerId(UUID brokerId) {
        return find("broker.id", brokerId).list();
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
     * On both the INSERT and the DO UPDATE branches the {@code version} column is
     * maintained: it starts at 0 on insert and increments by 1 on every successful
     * update, mirroring what Hibernate's {@code @Version} machinery would do for an
     * entity-flush. This keeps the version sequence monotonic across both write
     * styles, so optimistic-lock checks against a row last touched by a native
     * query still detect concurrent entity-based modifications.
     */
    public void upsertQuantity(String ticker, Long quantity, UUID brokerId) {
        var query = """
                INSERT INTO cedears (id, ticker, quantity, broker_id, version)
                VALUES (:id, :ticker, :quantity, :brokerId, 0)
                ON CONFLICT (ticker, broker_id)
                DO UPDATE SET
                    quantity = cedears.quantity + EXCLUDED.quantity,
                    version = cedears.version + 1
                """;

        getEntityManager()
                .createNativeQuery(query)
                .setParameter("id", UUID.randomUUID())
                .setParameter("ticker", ticker)
                .setParameter("quantity", quantity)
                .setParameter("brokerId", brokerId)
                .executeUpdate();
    }

    /**
     * Decrements a holding's quantity atomically, only if enough units are available.
     * The {@code quantity >= :quantity} guard combined with the {@code ck_cedears_quantity_non_negative}
     * CHECK constraint guarantees that the resulting quantity can never go negative,
     * regardless of concurrency. The exact-row count distinguishes "no such holding" (0)
     * from "insufficient balance" (also 0, but the existence check resolves it).
     * <p>
     * The {@code version} column is incremented by 1 on every successful update so the
     * optimistic-lock sequence stays monotonic across native UPDATEs and Hibernate
     * entity-flushes.
     */
    public int subtractQuantityIfEnough(String ticker, Long quantity, UUID brokerId) {
        var query = """
                UPDATE cedears
                SET quantity = quantity - :quantity,
                    version = version + 1
                WHERE upper(ticker) = upper(:ticker)
                  AND broker_id = :brokerId
                  AND quantity >= :quantity
                """;

        return getEntityManager()
                .createNativeQuery(query)
                .setParameter("ticker", ticker)
                .setParameter("quantity", quantity)
                .setParameter("brokerId", brokerId)
                .executeUpdate();
    }
}
