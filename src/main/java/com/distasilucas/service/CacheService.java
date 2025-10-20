package com.distasilucas.service;

import io.quarkus.cache.CacheInvalidate;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

import static com.distasilucas.constants.Constants.FIND_ALL_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.FIND_BROKER_BY_ID_CACHE;

@Slf4j
@ApplicationScoped
public class CacheService {

    @CacheInvalidate(cacheName = FIND_BROKER_BY_ID_CACHE)
    @CacheInvalidate(cacheName = FIND_ALL_BROKERS_CACHE)
    public void invalidateBrokerCaches(UUID id) {
        log.info("Invalidating caches [{}] [{}] for Broker with id [{}]", FIND_BROKER_BY_ID_CACHE, FIND_ALL_BROKERS_CACHE, id);
    }

    @CacheInvalidate(cacheName = FIND_ALL_BROKERS_CACHE)
    public void invalidateAllBrokersCache() {
        log.info("Invalidating cache [{}]", FIND_ALL_BROKERS_CACHE);
    }
}
