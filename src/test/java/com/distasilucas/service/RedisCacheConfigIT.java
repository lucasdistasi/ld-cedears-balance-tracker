package com.distasilucas.service;

import com.distasilucas.AbstractRedisIntegrationTest;
import io.quarkus.cache.CacheManager;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static com.distasilucas.constants.Constants.CEDEAR_CLIENT_TICKER_CACHE;
import static com.distasilucas.constants.Constants.DOLLAR_CCL_CACHE;
import static com.distasilucas.constants.Constants.FIND_ALL_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.FIND_BROKER_BY_ID_CACHE;
import static com.distasilucas.constants.Constants.FIND_BROKER_MANAGEMENT_BY_ID_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_ALL_CEDEARS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_BALANCE_SUMMARY_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_BROKER_PORTFOLIO_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_CEDEAR_DETAILS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_CEDEARS_CHANGE_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_HISTORICAL_BALANCE_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_TOP_CEDEARS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_TOP_GAINER_CACHE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@QuarkusTest
class RedisCacheConfigIT extends AbstractRedisIntegrationTest {

    @Inject
    CacheManager cacheManager;

    @Test
    void shouldHaveAllConfiguredCachesRegistered() {
        var expectedCaches = Set.of(
                CEDEAR_CLIENT_TICKER_CACHE,
                DOLLAR_CCL_CACHE,
                FIND_BROKER_BY_ID_CACHE,
                FIND_BROKER_MANAGEMENT_BY_ID_CACHE,
                FIND_ALL_BROKERS_CACHE,
                INSIGHTS_ALL_CEDEARS_CACHE,
                INSIGHTS_BALANCE_SUMMARY_CACHE,
                INSIGHTS_TOP_GAINER_CACHE,
                INSIGHTS_TOP_CEDEARS_CACHE,
                INSIGHTS_CEDEAR_DETAILS_CACHE,
                INSIGHTS_BROKERS_CACHE,
                INSIGHTS_BROKER_PORTFOLIO_CACHE,
                INSIGHTS_HISTORICAL_BALANCE_CACHE,
                INSIGHTS_CEDEARS_CHANGE_CACHE
        );

        assertNotNull(cacheManager);
        assertEquals(expectedCaches, cacheManager.getCacheNames());
    }
}
