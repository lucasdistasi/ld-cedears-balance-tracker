package com.distasilucas.service;

import com.distasilucas.AbstractRedisIntegrationTest;
import io.quarkus.cache.CacheManager;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@QuarkusTest
class RedisCacheConfigIT extends AbstractRedisIntegrationTest {

    @Inject
    CacheManager cacheManager;

    @Test
    void shouldHaveAllConfiguredCachesRegistered() {
        var expectedCaches = java.util.Set.of(
                "cedear-client-ticker-cache",
                "ccl-mid-price-cache",
                "find-broker-by-id-cache",
                "find-all-brokers-cache",
                "insights-all-cedears-cache",
                "insights-balance-summary-cache",
                "insights-top-gainer-cache",
                "insights-top-cedears-cache",
                "insights-cedear-details-cache",
                "insights-brokers-cache",
                "insights-historical-balance-cache"
        );

        assertNotNull(cacheManager);
        assertEquals(expectedCaches, cacheManager.getCacheNames());
    }
}
