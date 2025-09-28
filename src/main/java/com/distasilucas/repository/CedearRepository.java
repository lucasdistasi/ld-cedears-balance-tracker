package com.distasilucas.repository;

import com.distasilucas.entity.CedearEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@ApplicationScoped
public class CedearRepository implements PanacheRepositoryBase<CedearEntity, UUID> {

    public Optional<CedearEntity> findOptionalById(UUID id) {
        log.info("Searching Optional<CedearEntity> in database by id {}", id);

        return findByIdOptional(id);
    }

    public Optional<CedearEntity> findOptionalByTicker(String ticker) {
        log.info("Searching Optional<CedearEntity> in database by ticker {}", ticker);

        return find("ticker", ticker).firstResultOptional();
    }

    public List<CedearEntity> findAllList() {
        log.info("Searching List<CedearEntity> in database");

        return listAll();
    }
}
