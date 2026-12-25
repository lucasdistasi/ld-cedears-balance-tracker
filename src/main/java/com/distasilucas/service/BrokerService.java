package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import com.distasilucas.model.request.BrokerRequest;
import com.distasilucas.repository.BrokerRepository;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.distasilucas.constants.Constants.BROKER_NOT_FOUND;
import static com.distasilucas.constants.Constants.FIND_ALL_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.FIND_BROKER_BY_ID_CACHE;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class BrokerService {

    private final BrokerRepository brokerRepository;
    private final Event<CacheInvalidationTriggerEvent> cacheInvalidationEvent;

    @CacheResult(cacheName = FIND_BROKER_BY_ID_CACHE)
    public BrokerEntity findById(UUID id) {
        log.debug("Retrieving broker by id {}", id);

        return brokerRepository.findByIdOptional(id)
                .orElseThrow(() -> {
                    var message = String.format(BROKER_NOT_FOUND, id);

                    return new ApiException(message, Response.Status.NOT_FOUND);
                });
    }

    public boolean hasAssociatedCedearsForRead(UUID brokerId) {
        return brokerRepository.hasAssociatedCedearsForRead(brokerId);
    }

    public Set<UUID> findBrokerIdsWithAssociatedCedears(Collection<UUID> brokerIds) {
        return brokerRepository.findBrokerIdsWithAssociatedCedears(brokerIds);
    }

    @Transactional
    public BrokerEntity save(BrokerRequest brokerRequest) {
        log.info("Saving broker {}", brokerRequest);
        validateNameDoesNotExists(brokerRequest.name());
        var entity = new BrokerEntity(brokerRequest.name());

        brokerRepository.persist(entity);
        log.info("Saved Broker {}", entity);
        cacheInvalidationEvent.fire(CacheInvalidationTriggerEvent.brokerSaved());

        return entity;
    }

    @Transactional
    public BrokerEntity update(UUID id, BrokerRequest brokerRequest) {
        log.info("Updating broker with id {}", id);

        var existingBroker = brokerRepository.findByIdOptional(id)
                .orElseThrow(() -> new ApiException(
                        String.format(BROKER_NOT_FOUND, id),
                        Response.Status.NOT_FOUND
                ));
        var brokerName = brokerRequest.name();

        if (brokerName.equalsIgnoreCase(existingBroker.getName())) {
            log.debug("Broker with id {} already has the requested name", id);
            return existingBroker;
        }

        if (brokerRepository.hasAssociatedCedears(id)) {
            log.info("Broker with id {} has associated cedears and cannot be updated", id);
            throw new ApiException(
                    "Cannot update broker",
                    "Broker has associated cedears",
                    Response.Status.CONFLICT
            );
        }

        brokerRepository.validateNameDoesNotExists(brokerName, id);

        var entity = brokerRepository.update(id, brokerRequest);
        log.info("Updated broker in database with id {}. New name is {}", id, brokerName);
        cacheInvalidationEvent.fire(CacheInvalidationTriggerEvent.brokerMutated(id));

        return entity;
    }

    @CacheResult(cacheName = FIND_ALL_BROKERS_CACHE)
    public List<BrokerEntity> findAll() {
        log.debug("Retrieving all brokers");

        return brokerRepository.listAll();
    }

    @Transactional
    public void deleteById(UUID id) {
        log.info("Deleting broker with id {}", id);

        if (brokerRepository.hasAssociatedCedears(id)) {
            log.info("Broker with id {} has associated cedears and cannot be deleted", id);
            throw new ApiException(
                    "Cannot delete broker",
                    "Broker has associated cedears",
                    Response.Status.CONFLICT
            );
        }

        var result = brokerRepository.deleteById(id);

        if (result) {
            log.info("Deleted broker from database with id {}", id);
            cacheInvalidationEvent.fire(CacheInvalidationTriggerEvent.brokerMutated(id));
        } else {
            log.info("Broker with id {} was not found therefore none was deleted", id);
        }
    }

    private void validateNameDoesNotExists(String name) {
        log.debug("Validating if name {} already exists", name);

        brokerRepository.validateNameDoesNotExists(name);
    }
}
