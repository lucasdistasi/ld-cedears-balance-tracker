package com.distasilucas.repository;

import com.distasilucas.entity.CedearTransactionIdempotencyEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;

@ApplicationScoped
public class CedearTransactionIdempotencyRepository implements PanacheRepositoryBase<CedearTransactionIdempotencyEntity, String> {

    /**
     * Tries to register an idempotency key with the fingerprint of its request.
     * If the key is already stored, the existing fingerprint is left unchanged.
     * PostgreSQL performs the insert and conflict check atomically, so concurrent
     * requests using the same key cannot both register it as new.
     *
     * @param idempotencyKey unique key identifying the transaction request
     * @param requestFingerprint fingerprint used to compare later requests with this one
     * @return {@code 1} if the key was registered, or {@code 0} if it was already present
     */
    public int insertIfAbsent(String idempotencyKey, String requestFingerprint) {
        var query = """
                INSERT INTO cedear_transaction_idempotency (idempotency_key, request_fingerprint, created_at)
                VALUES (:idempotencyKey, :requestFingerprint, CURRENT_TIMESTAMP)
                ON CONFLICT (idempotency_key) DO NOTHING
                """;

        return getEntityManager()
                .createNativeQuery(query)
                .setParameter("idempotencyKey", idempotencyKey)
                .setParameter("requestFingerprint", requestFingerprint)
                .executeUpdate();
    }

    public long deleteCreatedAtOrBefore(LocalDateTime cutoff) {
        return delete("createdAt <= ?1", cutoff);
    }
}
