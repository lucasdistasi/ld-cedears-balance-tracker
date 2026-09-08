package com.distasilucas;

import com.distasilucas.config.RedisTestResource;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;

@QuarkusTest
@QuarkusTestResource(RedisTestResource.class)
public abstract class AbstractRedisIntegrationTest {

    @Inject
    protected RedisDataSource redisDataSource;

    @BeforeEach
    void clearRedis() {
        redisDataSource.execute("FLUSHDB");
    }
}
