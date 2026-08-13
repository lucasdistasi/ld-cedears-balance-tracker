package com.distasilucas.service;

import com.distasilucas.config.RedisCacheInvalidationProperties;
import com.distasilucas.model.event.CacheInvalidationEvent;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.pubsub.PubSubCommands;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@ApplicationScoped
public class RedisCacheInvalidationPublisher {

    private PubSubCommands<CacheInvalidationEvent> pubSubCommands;
    private final RedisDataSource redisDataSource;
    private final RedisCacheInvalidationProperties properties;

    @Inject
    public RedisCacheInvalidationPublisher(
            RedisDataSource redisDataSource,
            RedisCacheInvalidationProperties properties
    ) {
        this.redisDataSource = redisDataSource;
        this.properties = properties;
    }

    @PostConstruct
    void init() {
        if (properties.enabled()) {
            this.pubSubCommands = redisDataSource.pubsub(CacheInvalidationEvent.class);
        }
    }

    public void onCacheInvalidationEvent(@Observes(during = TransactionPhase.AFTER_SUCCESS) CacheInvalidationEvent event) {
        if (!properties.enabled()) {
            log.debug("Skipping Redis publish; cache-invalidation is disabled");
            return;
        }

        log.debug("Publishing cache invalidation event to Redis: {}", event);
        pubSubCommands.publish(properties.channel(), event);
    }
}