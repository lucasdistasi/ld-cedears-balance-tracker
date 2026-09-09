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
class RedisCacheInvalidationServiceCrossServiceIT extends AbstractRedisIntegrationTest {

    private static final String SPRING_KEY_SUFFIX = "::SimpleKey []";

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
    void cedearBoughtInvalidatesSpringPrefixedPortfolioKeys() {
        var keys = Set.of(
                "TOTAL_BALANCES_CACHE" + SPRING_KEY_SUFFIX,
                "PORTFOLIO_ALLOCATION_CACHE" + SPRING_KEY_SUFFIX,
                "TOP_ASSETS_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_BALANCE_SUMMARY_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_TOP_CACHE::USD",
                "CEDEARS_TOP_CACHE::ARS"
        );
        seedKeys(keys, "value");

        invalidationService.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        assertKeysMissing(keys);
    }

    @Test
    void cedearSoldInvalidatesSpringPrefixedPortfolioKeys() {
        var keys = Set.of(
                "TOTAL_BALANCES_CACHE" + SPRING_KEY_SUFFIX,
                "PORTFOLIO_ALLOCATION_CACHE" + SPRING_KEY_SUFFIX,
                "TOP_ASSETS_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_BALANCE_SUMMARY_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_TOP_CACHE::USD"
        );
        seedKeys(keys, "value");

        invalidationService.invalidate(CacheEventConstants.CEDEAR_SOLD_EVENT);

        assertKeysMissing(keys);
    }

    @Test
    void dailyBalanceUpdatedInvalidatesAllSpringPrefixedPortfolioKeys() {
        var keys = Set.of(
                "TOTAL_BALANCES_CACHE" + SPRING_KEY_SUFFIX,
                "PORTFOLIO_ALLOCATION_CACHE" + SPRING_KEY_SUFFIX,
                "DATES_BALANCES_CACHE" + SPRING_KEY_SUFFIX,
                "TOP_ASSETS_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_BALANCE_SUMMARY_CACHE" + SPRING_KEY_SUFFIX,
                "CEDEARS_TOP_CACHE::USD"
        );
        seedKeys(keys, "value");

        invalidationService.invalidate(CacheEventConstants.DAILY_BALANCE_UPDATED_EVENT);

        assertKeysMissing(keys);
    }

    @Test
    void bareKeysWithoutSeparatorAreNotDeleted() {
        var bareKeys = Set.of(
                "TOTAL_BALANCES_CACHE",
                "PORTFOLIO_ALLOCATION_CACHE",
                "TOP_ASSETS_CACHE",
                "CEDEARS_BALANCE_SUMMARY_CACHE",
                "DATES_BALANCES_CACHE",
                "CEDEARS_TOP_CACHE"
        );
        seedKeys(bareKeys, "value");

        invalidationService.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);
        invalidationService.invalidate(CacheEventConstants.CEDEAR_SOLD_EVENT);
        invalidationService.invalidate(CacheEventConstants.DAILY_BALANCE_UPDATED_EVENT);

        assertKeysExist(bareKeys);
    }

    @Test
    void unrelatedKeysAreNotDeleted() {
        var unrelated = Set.of(
                "some-other-key::1",
                "another:value",
                "totally_unrelated"
        );
        seedKeys(unrelated, "value");

        invalidationService.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        assertKeysExist(unrelated);
    }

    private void seedKeys(Set<String> keys, String value) {
        var values = redisDataSource.value(String.class, String.class);
        keys.forEach(k -> values.set(k, value));
    }

    private void assertKeysMissing(Set<String> keys) {
        var values = redisDataSource.value(String.class, String.class);
        keys.forEach(k -> assertNull(values.get(k),
                "Expected key [" + k + "] to be invalidated but it still exists"));
    }

    private void assertKeysExist(Set<String> keys) {
        var values = redisDataSource.value(String.class, String.class);
        keys.forEach(k -> assertNotNull(values.get(k),
                "Expected key [" + k + "] to still exist but it was invalidated"));
    }
}
