package com.distasilucas.service;

import com.distasilucas.config.RedisCacheInvalidationProperties;
import com.distasilucas.constants.CacheEventConstants;
import com.distasilucas.model.event.CacheInvalidationEvent;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.pubsub.PubSubCommands;
import io.quarkus.runtime.Startup;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.util.Set;

@Slf4j
@Startup
@ApplicationScoped
public class RedisCacheInvalidationListener {

    private static final Set<String> PRICE_EVENTS = Set.of(
            CacheEventConstants.CEDEAR_PRICE_UPDATED_EVENT,
            CacheEventConstants.CCL_PRICE_UPDATED_EVENT
    );

    private final RedisDataSource redisDataSource;
    private final CacheService cacheService;
    private final RedisCacheInvalidationProperties properties;
    private PubSubCommands.RedisSubscriber subscriber;

    @Inject
    public RedisCacheInvalidationListener(
            RedisDataSource redisDataSource,
            CacheService cacheService,
            RedisCacheInvalidationProperties properties
    ) {
        this.redisDataSource = redisDataSource;
        this.cacheService = cacheService;
        this.properties = properties;
    }

    @PostConstruct
    void subscribe() {
        if (!properties.enabled()) {
            log.debug("Redis cache invalidation listener is disabled (app.redis.cache-invalidation.enabled=false)");
            return;
        }

        log.info("Subscribing to Redis channel [{}] for cache invalidation events", properties.channel());

        PubSubCommands<CacheInvalidationEvent> pubSubCommands = redisDataSource.pubsub(CacheInvalidationEvent.class);
        this.subscriber = pubSubCommands.subscribe(properties.channel(), this::handleEvent);
    }

    @PreDestroy
    void unsubscribe() {
        if (subscriber != null) {
            log.info("Unsubscribing from Redis channel [{}]", properties.channel());
            subscriber.unsubscribe();
        }
    }

    void handleEvent(CacheInvalidationEvent event) {
        if (event == null) {
            log.warn("Received null cache invalidation event; ignoring");
            return;
        }

        log.debug("Received cache invalidation event: {}", event);

        if (!PRICE_EVENTS.contains(event.eventType()) || !CacheEventConstants.CEDEARS_SERVICE_SOURCE.equals(event.source())) {
            return;
        }

        if (CacheEventConstants.CCL_PRICE_UPDATED_EVENT.equals(event.eventType())) {
            cacheService.invalidateCachesOnCclPriceUpdate();
        } else {
            cacheService.invalidateCachesOnCedearPriceUpdate();
        }
    }
}
