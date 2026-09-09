package com.distasilucas.config;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.GenericContainer;

import java.util.Map;

public class RedisTestResource implements QuarkusTestResourceLifecycleManager {

    private static final String REDIS_IMAGE = "redis:8.10.0-alpine";

    private GenericContainer<?> redisContainer;

    @Override
    public Map<String, String> start() {
        redisContainer = new GenericContainer<>(REDIS_IMAGE).withExposedPorts(6379);
        redisContainer.start();

        return Map.of(
                "quarkus.redis.hosts", "redis://" + redisContainer.getHost() + ":" + redisContainer.getMappedPort(6379),
                "quarkus.cache.redis.invalidation-scan-size", "100"
        );
    }

    @Override
    public void stop() {
        if (redisContainer != null) {
            redisContainer.stop();
        }
    }
}
