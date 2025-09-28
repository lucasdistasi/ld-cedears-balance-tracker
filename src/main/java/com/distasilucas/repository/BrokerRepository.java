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

    public Optional<BrokerEntity> findOptionalByName(String name) {
        log.info("Searching Optional<BrokerEntity> in database by name {}", name);

        return find("name", name.toUpperCase())
                .firstResultOptional();
    }

    public List<BrokerEntity> findAllBrokers() {
        log.info("Searching List<BrokerEntity> in database");

        return listAll();
    }

    public BrokerEntity save(BrokerEntity entity) {
        log.info("Saving broker in database {}", entity);

        persist(entity);

        return entity;
    }

    public BrokerEntity update(UUID id, String name) {
        log.info("Updating broker in database with id {}", id);

        var nameUpperCase = name.toUpperCase();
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
