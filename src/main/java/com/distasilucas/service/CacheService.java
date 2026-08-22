package com.distasilucas.service;

import io.quarkus.cache.CacheInvalidate;
import io.quarkus.cache.CacheInvalidateAll;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

import static com.distasilucas.constants.Constants.CEDEAR_CLIENT_TICKER_CACHE;
import static com.distasilucas.constants.Constants.CCL_MID_PRICE_CACHE;
import static com.distasilucas.constants.Constants.FIND_ALL_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.FIND_BROKER_BY_ID_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_ALL_CEDEARS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_BALANCE_SUMMARY_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_BROKERS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_CEDEAR_DETAILS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_HISTORICAL_BALANCE_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_TOP_CEDEARS_CACHE;
import static com.distasilucas.constants.Constants.INSIGHTS_TOP_GAINER_CACHE;

@Slf4j
@ApplicationScoped
public class CacheService {

    @CacheInvalidate(cacheName = FIND_BROKER_BY_ID_CACHE)
    @CacheInvalidate(cacheName = FIND_ALL_BROKERS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_CEDEAR_DETAILS_CACHE)
    public void invalidateBrokerCaches(UUID id) {
        log.debug("Invalidating caches [{}] [{}] for Broker with id [{}]", FIND_BROKER_BY_ID_CACHE, FIND_ALL_BROKERS_CACHE, id);
    }

    @CacheInvalidate(cacheName = FIND_ALL_BROKERS_CACHE)
    public void invalidateAllBrokersCache() {
        log.debug("Invalidating cache [{}]", FIND_ALL_BROKERS_CACHE);
    }

    /**
     * Invalidates all insight caches affected by a BUY or SELL transaction.
     * <p>
     * The portfolio composition has changed, so any cached data derived from
     * owned cedears + live prices must be cleared. Historical balances are NOT
     * invalidated here because they are stored in the database and are only
     * updated by the scheduler.
     * <p>
     * {@code insights-cedear-details-cache} is keyed by ticker, so only the
     * specific ticker entry is removed. All other caches hold a single entry
     * (no-param or enum-keyed) and are fully cleared.
     *
     * @param ticker the ticker involved in the transaction
     */
    @CacheInvalidateAll(cacheName = INSIGHTS_ALL_CEDEARS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BALANCE_SUMMARY_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_TOP_GAINER_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_TOP_CEDEARS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BROKERS_CACHE)
    @CacheInvalidate(cacheName = INSIGHTS_CEDEAR_DETAILS_CACHE)
    public void invalidateInsightsCachesOnTransaction(String ticker) {
        log.debug("Invalidating insights caches after transaction for ticker [{}]", ticker);
    }

    /**
     * Invalidates insight caches that depend on {@code DateBalanceEntity} records.
     * <p>
     * Called by the scheduler after every balance upsert so that the balance
     * summary (which reads yesterday's stored balance) and all historical
     * balance ranges reflect the newly persisted data.
     */
    @CacheInvalidateAll(cacheName = INSIGHTS_BALANCE_SUMMARY_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_HISTORICAL_BALANCE_CACHE)
    public void invalidateInsightsCachesOnDateBalanceUpdate() {
        log.debug("Invalidating caches [{}] [{}] after date balance update", INSIGHTS_BALANCE_SUMMARY_CACHE, INSIGHTS_HISTORICAL_BALANCE_CACHE);
    }

    /**
     * Invalidates every local cache that depends on the latest cedear prices
     * coming from {@code ld-cedears-service}.
     * <p>
     * Triggered by a {@code CedearPriceUpdated} event received over the Redis
     * pub/sub channel when {@code ld-cedears-service} refreshes prices. All
     * insight caches that derive from price × quantity must be cleared, along
     * with the REST-client ticker cache (which holds the previous price snapshot).
     */
    @CacheInvalidateAll(cacheName = CEDEAR_CLIENT_TICKER_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_ALL_CEDEARS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BALANCE_SUMMARY_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_TOP_GAINER_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_TOP_CEDEARS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BROKERS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_CEDEAR_DETAILS_CACHE)
    public void invalidateCachesOnCedearPriceUpdate() {
        log.debug("Invalidating caches after cedear price update");
    }

    /**
     * Invalidates the local CCL mid price cache.
     * <p>
     * Triggered by a {@code CclPriceUpdated} event received over the Redis
     * pub/sub channel when {@code ld-cedears-service} refreshes its CCL
     * historical prices. The 20-minute TTL acts as a safety net; the pub/sub
     * event is the primary invalidation path.
     */
    @CacheInvalidateAll(cacheName = CCL_MID_PRICE_CACHE)
    public void invalidateCachesOnCclPriceUpdate() {
        log.debug("Invalidating cache [{}] after CCL price update", CCL_MID_PRICE_CACHE);
    }

    @CacheInvalidateAll(cacheName = INSIGHTS_ALL_CEDEARS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BALANCE_SUMMARY_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_TOP_GAINER_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_TOP_CEDEARS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_BROKERS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_CEDEAR_DETAILS_CACHE)
    @CacheInvalidateAll(cacheName = INSIGHTS_HISTORICAL_BALANCE_CACHE)
    public void invalidateAllInsightsCaches() {
        log.debug("Invalidating all insight caches");
    }
}