package com.distasilucas.repository;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.request.BrokerRequest;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Parameters;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class BrokerRepository implements PanacheRepositoryBase<BrokerEntity, UUID> {

    public Optional<BrokerEntity> findOptionalById(UUID id) {
        return findByIdOptional(id);
    }

    public void validateNameDoesNotExists(String name) {
        var exists = find("name ILIKE :name", Parameters.with("name", name))
                .firstResultOptional();

        if (exists.isPresent()) {
            var message = String.format("Broker with name %s already exists", name);
            throw new ApiException(message, Response.Status.BAD_REQUEST);
        }
    }

    public List<BrokerEntity> findAllBrokers() {
        return listAll();
    }

    public BrokerEntity save(BrokerEntity entity) {
        persist(entity);

        return entity;
    }

    public BrokerEntity update(UUID id, BrokerRequest brokerRequest) {
        var brokerName = brokerRequest.name();
        var result = update("name = ?1 where id = ?2", brokerName, id);

        if (result == 0) {
            var message = String.format("Broker with id %s not found", id);
            throw new NotFoundException(message);
        }

        return brokerRequest.toUpdatedEntity(id);
    }

    public boolean delete(UUID id) {
        return deleteById(id);
    }
}
