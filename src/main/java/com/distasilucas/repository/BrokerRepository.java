package com.distasilucas.repository;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.request.BrokerRequest;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.Response;

import java.util.UUID;

import static com.distasilucas.constants.Constants.BROKER_NOT_FOUND;

@ApplicationScoped
public class BrokerRepository implements PanacheRepositoryBase<BrokerEntity, UUID> {

    public void validateNameDoesNotExists(String name) {
        var exists = find("name ILIKE ?1", name)
                .firstResultOptional();

        if (exists.isPresent()) {
            var message = String.format("Broker with name %s already exists", name);
            throw new ApiException(message, Response.Status.BAD_REQUEST);
        }
    }

    public BrokerEntity update(UUID id, BrokerRequest brokerRequest) {
        var brokerName = brokerRequest.name();
        var result = update("name = ?1 where id = ?2", brokerName, id);

        if (result == 0) {
            var message = String.format(BROKER_NOT_FOUND, id);
            throw new ApiException(message, Response.Status.NOT_FOUND);
        }

        return brokerRequest.toUpdatedEntity(id);
    }
}
