package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.Broker;
import com.distasilucas.model.BrokerManagement;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import com.distasilucas.repository.BrokerRepository;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.UUID;

import static com.distasilucas.constants.Constants.BROKER_NOT_FOUND;
import static com.distasilucas.constants.Constants.FIND_ALL_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.FIND_BROKER_BY_ID_CACHE;
import static com.distasilucas.constants.Constants.FIND_BROKER_MANAGEMENT_BY_ID_CACHE;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class BrokerService {

    private final BrokerRepository brokerRepository;
    private final Event<CacheInvalidationTriggerEvent> cacheInvalidationEvent;

    @CacheResult(cacheName = FIND_BROKER_BY_ID_CACHE)
    public Broker findById(UUID id) {
        log.debug("Retrieving broker by id {}", id);

        return toModel(findBrokerEntityOrThrow(id));
    }

    @CacheResult(cacheName = FIND_BROKER_MANAGEMENT_BY_ID_CACHE)
    public BrokerManagement findByIdForManagement(UUID id) {
        var broker = toModel(findBrokerEntityOrThrow(id));
        return toManagement(broker, brokerRepository.hasAssociatedCedearsForRead(id));
    }

    @Transactional
    public BrokerManagement save(String brokerName) {
        log.info("Saving broker {}", brokerName);
        validateNameDoesNotExists(brokerName);
        var broker = toModel(brokerRepository.persistBroker(brokerName));
        log.info("Saved Broker {}", broker);
        cacheInvalidationEvent.fire(CacheInvalidationTriggerEvent.brokerSaved());

        return toManagement(broker, false);
    }

    @Transactional
    public BrokerManagement update(UUID id, String brokerName) {
        log.info("Updating broker with id {}", id);

        var existingBrokerEntity = findBrokerEntityOrThrow(id);
        var existingBroker = toModel(existingBrokerEntity);

        if (brokerName.equalsIgnoreCase(existingBroker.name())) {
            log.debug("Broker with id {} already has the requested name", id);
            return toManagement(existingBroker, brokerRepository.hasAssociatedCedearsForRead(id));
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

        var broker = toModel(brokerRepository.update(existingBrokerEntity, brokerName));
        log.info("Updated broker in database with id {}. New name is {}", id, brokerName);
        cacheInvalidationEvent.fire(CacheInvalidationTriggerEvent.brokerMutated(id));

        return toManagement(broker, false);
    }

    @CacheResult(cacheName = FIND_ALL_BROKERS_CACHE)
    public List<BrokerManagement> findAllForManagement() {
        log.debug("Retrieving all brokers");

        var entities = brokerRepository.listAll();
        if (entities.isEmpty()) {
            return List.of();
        }

        var brokers = entities.stream()
                .map(this::toModel)
                .toList();
        var brokerIds = brokers.stream()
                .map(Broker::id)
                .toList();
        var brokerIdsWithAssociatedCedears = brokerRepository.findBrokerIdsWithAssociatedCedears(brokerIds);

        return brokers.stream()
                .map(broker -> toManagement(broker, brokerIdsWithAssociatedCedears.contains(broker.id())))
                .toList();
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

    private BrokerManagement toManagement(Broker broker, boolean hasAssociatedCedears) {
        var canManage = !hasAssociatedCedears;
        return new BrokerManagement(broker, canManage, canManage);
    }

    private Broker toModel(BrokerEntity entity) {
        return new Broker(entity.getId(), entity.getName());
    }

    private void validateNameDoesNotExists(String name) {
        log.debug("Validating if name {} already exists", name);

        brokerRepository.validateNameDoesNotExists(name);
    }

    private BrokerEntity findBrokerEntityOrThrow(UUID id) {
        return brokerRepository.findByIdOptional(id)
                .orElseThrow(() -> {
                    var message = String.format(BROKER_NOT_FOUND, id);

                    return new ApiException(message, Response.Status.NOT_FOUND);
                });
    }
}
