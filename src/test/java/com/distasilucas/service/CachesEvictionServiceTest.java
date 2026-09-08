package com.distasilucas.service;

import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static com.distasilucas.constants.CacheEventConstants.CEDEAR_BOUGHT_EVENT;
import static com.distasilucas.constants.CacheEventConstants.CEDEAR_SOLD_EVENT;
import static com.distasilucas.constants.CacheEventConstants.DAILY_BALANCE_UPDATED_EVENT;
import static org.mockito.Mockito.inOrder;

@ExtendWith(MockitoExtension.class)
class CachesEvictionServiceTest {

    @Mock
    private CacheService cacheServiceMock;

    @Mock
    private RedisCacheInvalidationService redisCacheInvalidationServiceMock;

    private CachesEvictionService cachesEvictionService;

    @BeforeEach
    void setUp() {
        cachesEvictionService = new CachesEvictionService(cacheServiceMock, redisCacheInvalidationServiceMock);
    }

    @Test
    void shouldEvictAllBrokersCacheAndInsightsDetailsOnBrokerSaved() {
        cachesEvictionService.onCacheInvalidation(CacheInvalidationTriggerEvent.brokerSaved());

        var inOrder = inOrder(cacheServiceMock, redisCacheInvalidationServiceMock);
        inOrder.verify(cacheServiceMock).evictAllBrokersCache();
        inOrder.verify(cacheServiceMock).evictInsightsCedearDetails();
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void shouldEvictBrokerCachesByIdAndInsightsDetailsOnBrokerMutated() {
        var brokerId = UUID.randomUUID();

        cachesEvictionService.onCacheInvalidation(CacheInvalidationTriggerEvent.brokerMutated(brokerId));

        var inOrder = inOrder(cacheServiceMock, redisCacheInvalidationServiceMock);
        inOrder.verify(cacheServiceMock).evictBrokerCaches(brokerId);
        inOrder.verify(cacheServiceMock).evictInsightsCedearDetails();
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void shouldEvictInsightsCachesAndInvalidateCrossServiceOnCedearBought() {
        var ticker = "SPY";

        cachesEvictionService.onCacheInvalidation(CacheInvalidationTriggerEvent.cedearBought(ticker));

        var inOrder = inOrder(cacheServiceMock, redisCacheInvalidationServiceMock);
        inOrder.verify(cacheServiceMock).evictInsightsCachesOnTransaction(ticker);
        inOrder.verify(redisCacheInvalidationServiceMock).invalidate(CEDEAR_BOUGHT_EVENT);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void shouldEvictInsightsCachesAndInvalidateCrossServiceOnCedearSold() {
        var ticker = "AAPL";

        cachesEvictionService.onCacheInvalidation(CacheInvalidationTriggerEvent.cedearSold(ticker));

        var inOrder = inOrder(cacheServiceMock, redisCacheInvalidationServiceMock);
        inOrder.verify(cacheServiceMock).evictInsightsCachesOnTransaction(ticker);
        inOrder.verify(redisCacheInvalidationServiceMock).invalidate(CEDEAR_SOLD_EVENT);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void shouldEvictInsightsDateBalanceCachesAndInvalidateCrossServiceOnDateBalanceUpdated() {
        cachesEvictionService.onCacheInvalidation(CacheInvalidationTriggerEvent.dateBalanceUpdated());

        var inOrder = inOrder(cacheServiceMock, redisCacheInvalidationServiceMock);
        inOrder.verify(cacheServiceMock).evictInsightsCachesOnDateBalanceUpdate();
        inOrder.verify(redisCacheInvalidationServiceMock).invalidate(DAILY_BALANCE_UPDATED_EVENT);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void shouldNotInvalidateCrossServiceForBrokerTriggers() {
        var brokerId = UUID.randomUUID();

        cachesEvictionService.onCacheInvalidation(CacheInvalidationTriggerEvent.brokerSaved());
        cachesEvictionService.onCacheInvalidation(CacheInvalidationTriggerEvent.brokerMutated(brokerId));

        var inOrder = inOrder(cacheServiceMock, redisCacheInvalidationServiceMock);
        inOrder.verify(cacheServiceMock).evictAllBrokersCache();
        inOrder.verify(cacheServiceMock).evictInsightsCedearDetails();
        inOrder.verify(cacheServiceMock).evictBrokerCaches(brokerId);
        inOrder.verify(cacheServiceMock).evictInsightsCedearDetails();
        inOrder.verifyNoMoreInteractions();
    }
}
