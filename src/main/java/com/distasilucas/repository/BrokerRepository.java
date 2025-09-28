package com.distasilucas.repository;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@ApplicationScoped
public class BrokerRepository implements PanacheRepositoryBase<BrokerEntity, UUID> {

    public Optional<BrokerEntity> findOptionalById(UUID id) {
        log.info("Searching Optional<BrokerEntity> in database by id {}", id);

        return findByIdOptional(id);
    }

    public List<BrokerEntity> findAllBrokers() {
        log.info("Searching List<BrokerEntity> in database");

        return listAll();
    }

    public BrokerEntity save(BrokerEntity entity) {
        var brokerName = entity.getName().toUpperCase();
        var result = find("name", brokerName).firstResultOptional();

        if (result.isPresent()) {
            var message = String.format("Broker with name %s already exists", brokerName);
            throw new ApiException(message, Response.Status.BAD_REQUEST);
        }

        persist(entity);
        log.info("Saved Broker {}", entity);

        return entity;
    }

    public BrokerEntity update(UUID id, String name) {
        var nameUpperCase = name.toUpperCase();
        var exists = find("name", nameUpperCase).firstResultOptional();

        if (exists.isPresent()) {
            var message = String.format("Broker with name %s already exists", nameUpperCase);
            throw new ApiException(message, Response.Status.BAD_REQUEST);
        }

        var result = update("name = ?1 where id = ?2", nameUpperCase, id);

        if (result == 0) {
            throw new ApiException("Broker does not exists", Response.Status.NOT_FOUND);
        }
        log.info("Updated broker in database with id {}. New name is {}", id, nameUpperCase);

        return new BrokerEntity(id, name);
    }

    public void delete(UUID id) {
        log.info("Deleting broker from database with id {}", id);

        var result = deleteById(id);

        if (result) {
            log.info("Deleted broker from database with id {}", id);
        } else {
            log.info("Broker with id {} was not found", id);
        }
    }
}
