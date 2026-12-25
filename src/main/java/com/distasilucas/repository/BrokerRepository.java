package com.distasilucas.repository;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.request.BrokerRequest;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.Response;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

import static com.distasilucas.constants.Constants.BROKER_NOT_FOUND;

@ApplicationScoped
public class BrokerRepository implements PanacheRepositoryBase<BrokerEntity, UUID> {

    public boolean hasAssociatedCedearsForRead(UUID brokerId) {
        String query = """
                SELECT cedear.id
                FROM CedearEntity cedear
                WHERE cedear.broker.id = :brokerId
                """;
        return !getEntityManager()
                .createQuery(query, UUID.class)
                .setParameter("brokerId", brokerId)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    public Set<UUID> findBrokerIdsWithAssociatedCedears(Collection<UUID> brokerIds) {
        if (brokerIds.isEmpty()) {
            return Set.of();
        }

        var query = """
                SELECT DISTINCT cedear.broker.id
                FROM CedearEntity cedear
                WHERE cedear.broker.id IN :brokerIds
                """;
        return Set.copyOf(getEntityManager()
                .createQuery(query, UUID.class)
                .setParameter("brokerIds", brokerIds)
                .getResultList());
    }

    /**
     * Returns whether the broker has any associated cedears, while holding a
     * {@code PESSIMISTIC_WRITE} lock on the broker row.
     * <p>
     * PostgreSQL FK validation forces a concurrent {@code INSERT INTO cedears}
     * (a buy) to take a {@code FOR KEY SHARE} lock on the parent broker row, so
     * this {@code FOR UPDATE} lock on the broker row serializes the broker
     * delete with the cedear insert and prevents a TOCTOU between the check
     * and the actual delete. Both the check and the lock are performed
     * atomically in a single round-trip.
     * <p>
     * Using a scalar subquery with EXISTS keeps the outer query free of {@code GROUP BY}
     * / {@code DISTINCT} so the statement also works against the H2 test
     * datasource (which forbids {@code FOR UPDATE} over grouped selects), while
     * being more efficient than a full COUNT.
     */
    public boolean hasAssociatedCedears(UUID brokerId) {
        var query = """
                SELECT CASE
                         WHEN EXISTS (SELECT 1 FROM cedears WHERE broker_id = :brokerId) THEN 1
                         ELSE 0
                       END
                FROM brokers b
                WHERE b.id = :brokerId
                FOR UPDATE
                """;
        var results = getEntityManager()
                .createNativeQuery(query, Integer.class)
                .setParameter("brokerId", brokerId)
                .getResultList();

        if (results.isEmpty()) {
            return false;
        }

        return results.getFirst() == 1;
    }

    public void validateNameDoesNotExists(String name) {
        var query = "name ILIKE ?1";
        var exists = find(query, name)
                .firstResultOptional();

        if (exists.isPresent()) {
            var message = String.format("Broker with name %s already exists", name);
            throw new ApiException(message, Response.Status.CONFLICT);
        }
    }

    public void validateNameDoesNotExists(String name, UUID excludingBrokerId) {
        var query = "name ILIKE ?1 and id <> ?2";
        var exists = find(query, name, excludingBrokerId)
                .firstResultOptional();

        if (exists.isPresent()) {
            var message = String.format("Broker with name %s already exists", name);
            throw new ApiException(message, Response.Status.CONFLICT);
        }
    }

    public BrokerEntity update(UUID id, BrokerRequest brokerRequest) {
        var brokerName = brokerRequest.name();
        var query = "name = ?1 where id = ?2";
        var result = update(query, brokerName, id);

        if (result == 0) {
            var message = String.format(BROKER_NOT_FOUND, id);
            throw new ApiException(message, Response.Status.NOT_FOUND);
        }

        return brokerRequest.toUpdatedEntity(id);
    }
}
