package com.distasilucas.service;

import com.distasilucas.cdi.LoggedCacheEvict;
import io.quarkus.cache.CacheInvalidate;
import io.quarkus.cache.CacheInvalidateAll;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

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

@Slf4j
@ApplicationScoped
public class CacheService {

    @LoggedCacheEvict
    @CacheInvalidate(cacheName = FIND_BROKER_BY_ID_CACHE)
    @CacheInvalidate(cacheName = FIND_BROKER_MANAGEMENT_BY_ID_CACHE)
    @CacheInvalidate(cacheName = INSIGHTS_BROKER_PORTFOLIO_CACHE)
    @CacheInvalidateAll(cacheName = FIND_ALL_BROKERS_CACHE)
    public void evictBrokerCaches(UUID id) {
        log.debug("Invalidating broker caches [{}] [{}] [{}] for Broker with id [{}]", FIND_BROKER_BY_ID_CACHE, FIND_ALL_BROKERS_CACHE, INSIGHTS_BROKER_PORTFOLIO_CACHE, id);
    }

    @LoggedCacheEvict
    @CacheInvalidateAll(cacheName = FIND_ALL_BROKERS_CACHE)
    public void evictAllBrokersCache() {
        log.debug("Invalidating cache [{}]", FIND_ALL_BROKERS_CACHE);
    }

    @LoggedCacheEvict
    @CacheInvalidateAll(cacheName = INSIGHTS_CEDEAR_DETAILS_CACHE)
    public void evictInsightsCedearDetails() {
        log.debug("Invalidating cache [{}] after broker change", INSIGHTS_CEDEAR_DETAILS_CACHE);
    }

    @LoggedCacheEvict
    @CacheInvalidateAll(cacheName = INSIGHTS_ALL_CEDEARS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BALANCE_SUMMARY_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_TOP_GAINER_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_TOP_CEDEARS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BROKERS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BROKER_PORTFOLIO_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_CEDEARS_CHANGE_CACHE)
    @CacheInvalidateAll(cacheName = FIND_ALL_BROKERS_CACHE)
    @CacheInvalidateAll(cacheName = FIND_BROKER_MANAGEMENT_BY_ID_CACHE)
    @CacheInvalidate(cacheName = INSIGHTS_CEDEAR_DETAILS_CACHE)
    public void evictCachesOnCedearTransaction(String ticker) {
        log.debug("Invalidating caches after CEDEAR transaction for ticker [{}]", ticker);
    }

    @LoggedCacheEvict
    @CacheInvalidateAll(cacheName = INSIGHTS_BALANCE_SUMMARY_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_HISTORICAL_BALANCE_CACHE)
    public void evictInsightsCachesOnDateBalanceUpdate() {
        log.debug("Invalidating caches [{}] [{}] after date balance update", INSIGHTS_BALANCE_SUMMARY_CACHE, INSIGHTS_HISTORICAL_BALANCE_CACHE);
    }
}
