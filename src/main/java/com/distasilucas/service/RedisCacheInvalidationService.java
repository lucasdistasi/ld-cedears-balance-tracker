package com.distasilucas.service;

import com.distasilucas.config.RedisProperties;
import com.distasilucas.model.CacheNamespace;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyScanArgs;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.distasilucas.constants.CacheEventConstants.CEDEAR_BOUGHT_EVENT;
import static com.distasilucas.constants.CacheEventConstants.CEDEAR_SOLD_EVENT;
import static com.distasilucas.constants.CacheEventConstants.DAILY_BALANCE_UPDATED_EVENT;

@Slf4j
@ApplicationScoped
public class RedisCacheInvalidationService {

    private static final long SCAN_COUNT = 100L;
    private static final String SPRING_CACHE_KEY_SEPARATOR = "::";
    private static final String TOTAL_BALANCES_CACHE = "TOTAL_BALANCES_CACHE";
    private static final String PORTFOLIO_ALLOCATION_CACHE = "PORTFOLIO_ALLOCATION_CACHE";
    private static final String TOP_ASSETS_CACHE = "TOP_ASSETS_CACHE";
    private static final String CEDEARS_BALANCE_SUMMARY_CACHE = "CEDEARS_BALANCE_SUMMARY_CACHE";
    private static final String CEDEARS_TOP_CACHE = "CEDEARS_TOP_CACHE";
    private static final Map<String, Set<CacheNamespace>> EVENT_CACHES = Map.of(
            CEDEAR_BOUGHT_EVENT, Set.of(
                    spring(TOTAL_BALANCES_CACHE),
                    spring(PORTFOLIO_ALLOCATION_CACHE),
                    spring(TOP_ASSETS_CACHE),
                    spring(CEDEARS_BALANCE_SUMMARY_CACHE),
                    spring(CEDEARS_TOP_CACHE)
            ),
            CEDEAR_SOLD_EVENT, Set.of(
                    spring(TOTAL_BALANCES_CACHE),
                    spring(PORTFOLIO_ALLOCATION_CACHE),
                    spring(TOP_ASSETS_CACHE),
                    spring(CEDEARS_BALANCE_SUMMARY_CACHE),
                    spring(CEDEARS_TOP_CACHE)
            ),
            DAILY_BALANCE_UPDATED_EVENT, Set.of(
                    spring(TOTAL_BALANCES_CACHE),
                    spring(PORTFOLIO_ALLOCATION_CACHE),
                    spring("DATES_BALANCES_CACHE"),
                    spring(TOP_ASSETS_CACHE),
                    spring(CEDEARS_BALANCE_SUMMARY_CACHE),
                    spring(CEDEARS_TOP_CACHE)
            )
    );

    private final RedisDataSource redisDataSource;
    private final RedisProperties properties;

    @Inject
    public RedisCacheInvalidationService(RedisDataSource redisDataSource, RedisProperties properties) {
        this.redisDataSource = redisDataSource;
        this.properties = properties;
    }

    @PostConstruct
    void init() {
        if (!properties.enabled()) {
            log.debug("Redis cache invalidation is disabled (app.redis.enabled=false)");
        } else {
            log.info("Redis cache invalidation enabled. Cross-service invalidation will run against Redis");
        }
    }

    public void invalidate(String eventType) {
        if (!properties.enabled()) {
            return;
        }

        if (eventType == null || eventType.isBlank()) {
            log.debug("Skipping Redis cache invalidation for blank event type");
            return;
        }

        var caches = EVENT_CACHES.get(eventType);

        if (caches == null) {
            log.debug("No Redis cache invalidation mapping for event {}", eventType);
            return;
        }

        caches.forEach(this::clearCache);
    }

    private void clearCache(CacheNamespace cache) {
        var foundKeys = scanKeys(cache);

        if (foundKeys.isEmpty()) {
            log.debug("No Redis keys found for cache [{}]", cache.name());
            return;
        }

        var deleted = redisDataSource.key().del(foundKeys.toArray(new String[0]));
        log.debug("Invalidated cache [{}], deleted [{}] Redis keys", cache.name(), deleted);
    }

    private Set<String> scanKeys(CacheNamespace cache) {
        var keyPattern = cache.name() + cache.separator() + "*";
        var foundKeys = new HashSet<String>();

        try {
            var keyScanArgs = new KeyScanArgs()
                    .match(keyPattern)
                    .count(SCAN_COUNT);
            var cursor = redisDataSource.key()
                    .scan(keyScanArgs);

            while (cursor.hasNext()) {
                foundKeys.addAll(cursor.next());
            }
        } catch (Exception e) {
            log.error("Error scanning Redis keys for pattern: {}", keyPattern, e);
        }

        return foundKeys;
    }

    private static CacheNamespace spring(String name) {
        return new CacheNamespace(name, SPRING_CACHE_KEY_SEPARATOR);
    }
}
