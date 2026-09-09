package com.distasilucas.service;

import com.distasilucas.AbstractRedisIntegrationTest;
import com.distasilucas.config.RedisProperties;
import com.distasilucas.constants.CacheEventConstants;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class RedisCacheInvalidationServiceIT extends AbstractRedisIntegrationTest {

    private static final String SPRING_KEY_SUFFIX = "::SimpleKey []";
    private static final String SPRING_KEYED_SUFFIX = "::USD";

    @Inject
    RedisCacheInvalidationService invalidationService;

    @Inject
    RedisProperties redisProperties;

    @Inject
    RedisDataSource redisDataSource;

    @BeforeEach
    void assertRedisEnabled() {
        assertNotNull(invalidationService);
        assertTrue(redisProperties.enabled(),
                "Redis cache invalidation must be enabled for these tests");
    }

    @Test
    void shouldDoNothingOnUnknownEvent() {
        seedKey("unrelated:key", "value");

        invalidationService.invalidate("UNKNOWN_EVENT");

        assertKeyExists("unrelated:key");
    }

    @Test
    void shouldDoNothingOnBlankEvent() {
        seedKey("unrelated:key", "value");

        invalidationService.invalidate("   ");

        assertKeyExists("unrelated:key");
    }

    @Test
    void shouldDeleteSpringPrefixedKeysOnCedearBought() {
        var springKeys = Set.of(
                "TOTAL_BALANCES_CACHE" + SPRING_KEY_SUFFIX,
                "PORTFOLIO_ALLOCATION_CACHE" + SPRING_KEY_SUFFIX,
                "TOP_ASSETS_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_BALANCE_SUMMARY_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_TOP_CACHE" + SPRING_KEYED_SUFFIX,
                "CEDEARS_TOP_CACHE::ARS"
        );
        var unrelated = "unrelated:key";
        seedKeys(springKeys, "value");
        seedKey(unrelated, "value");

        invalidationService.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        assertKeysMissing(springKeys);
        assertKeyExists(unrelated);
    }

    @Test
    void shouldDeleteAllSpringKeysOnCedearSold() {
        var springKeys = Set.of(
                "TOTAL_BALANCES_CACHE" + SPRING_KEY_SUFFIX,
                "PORTFOLIO_ALLOCATION_CACHE" + SPRING_KEY_SUFFIX,
                "TOP_ASSETS_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_BALANCE_SUMMARY_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_TOP_CACHE::USD"
        );
        seedKeys(springKeys, "value");

        invalidationService.invalidate(CacheEventConstants.CEDEAR_SOLD_EVENT);

        assertKeysMissing(springKeys);
    }

    @Test
    void shouldDeleteAllSpringKeysOnDailyBalanceUpdated() {
        var springKeys = Set.of(
                "DATES_BALANCES_CACHE" + SPRING_KEY_SUFFIX,
                "TOTAL_BALANCES_CACHE" + SPRING_KEY_SUFFIX,
                "PORTFOLIO_ALLOCATION_CACHE" + SPRING_KEY_SUFFIX,
                "TOP_ASSETS_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_BALANCE_SUMMARY_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_TOP_CACHE::USD"
        );
        seedKeys(springKeys, "value");

        invalidationService.invalidate(CacheEventConstants.DAILY_BALANCE_UPDATED_EVENT);

        assertKeysMissing(springKeys);
    }

    @Test
    void shouldNotDeleteUnrelatedKeys() {
        seedKey("unrelated:key", "value");
        seedKey("another:key", "value");

        invalidationService.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        assertKeyExists("unrelated:key");
        assertKeyExists("another:key");
    }

    @Test
    void shouldNotDeleteBareKeysWithoutSeparator() {
        var bareKeys = Set.of(
                "TOTAL_BALANCES_CACHE",
                "PORTFOLIO_ALLOCATION_CACHE",
                "TOP_ASSETS_CACHE",
                "CEDEARS_BALANCE_SUMMARY_CACHE",
                "CEDEARS_TOP_CACHE"
        );
        seedKeys(bareKeys, "value");

        invalidationService.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        assertKeysExist(bareKeys);
    }

    private void seedKey(String key, String value) {
        var values = redisDataSource.value(String.class, String.class);
        values.set(key, value);
    }

    private void seedKeys(Set<String> keys, String value) {
        var values = redisDataSource.value(String.class, String.class);
        keys.forEach(k -> values.set(k, value));
    }

    private void assertKeyExists(String key) {
        var values = redisDataSource.value(String.class, String.class);
        assertNotNull(values.get(key), "Expected key [" + key + "] to exist in Redis");
    }

    private void assertKeysExist(Set<String> keys) {
        var values = redisDataSource.value(String.class, String.class);
        keys.forEach(k -> assertNotNull(values.get(k), "Expected key [" + k + "] to exist in Redis"));
    }

    private void assertKeysMissing(Set<String> keys) {
        var values = redisDataSource.value(String.class, String.class);
        keys.forEach(k -> assertNull(values.get(k), "Expected key [" + k + "] to be missing from Redis"));
    }
}
