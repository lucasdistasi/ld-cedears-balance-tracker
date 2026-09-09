package com.distasilucas.service;

import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class CachesEvictionService {

    private final CacheService cacheService;
    private final RedisCacheInvalidationService redisCacheInvalidationService;

    public void onCacheInvalidation(@Observes(during = TransactionPhase.AFTER_SUCCESS) CacheInvalidationTriggerEvent event) {
        switch (event.trigger()) {
            case BROKER_SAVED -> {
                cacheService.evictAllBrokersCache();
                cacheService.evictInsightsCedearDetails();
            }
            case BROKER_MUTATED -> {
                cacheService.evictBrokerCaches(event.brokerId());
                cacheService.evictInsightsCedearDetails();
            }
            case CEDEAR_BOUGHT, CEDEAR_SOLD -> {
                cacheService.evictInsightsCachesOnTransaction(event.ticker());
                redisCacheInvalidationService.invalidate(event.trigger().crossServiceEventType());
            }
            case DATE_BALANCE_UPDATED -> {
                cacheService.evictInsightsCachesOnDateBalanceUpdate();
                redisCacheInvalidationService.invalidate(event.trigger().crossServiceEventType());
            }
        }
    }
}
