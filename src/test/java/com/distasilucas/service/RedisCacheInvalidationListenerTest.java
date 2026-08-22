package com.distasilucas.service;

import com.distasilucas.config.RedisCacheInvalidationProperties;
import com.distasilucas.constants.CacheEventConstants;
import com.distasilucas.model.event.CacheInvalidationEvent;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.pubsub.PubSubCommands;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisCacheInvalidationListenerTest {

    @Mock
    private RedisDataSource redisDataSourceMock;

    @Mock
    private CacheService cacheServiceMock;

    @Mock
    private PubSubCommands<CacheInvalidationEvent> pubSubCommandsMock;

    @Mock
    private PubSubCommands.RedisSubscriber subscriberMock;

    @Mock
    private RedisCacheInvalidationProperties propertiesMock;

    private RedisCacheInvalidationListener listener;

    @BeforeEach
    void setUp() {
        lenient().when(propertiesMock.enabled()).thenReturn(true);
        lenient().when(propertiesMock.channel()).thenReturn("cache-invalidation.v1");

        listener = new RedisCacheInvalidationListener(redisDataSourceMock, cacheServiceMock, propertiesMock);
    }

    @Test
    void shouldSubscribeToChannelWhenEnabled() {
        when(redisDataSourceMock.pubsub(CacheInvalidationEvent.class)).thenReturn(pubSubCommandsMock);
        when(pubSubCommandsMock.subscribe(eq("cache-invalidation.v1"), any())).thenReturn(subscriberMock);

        listener.subscribe();

        verify(pubSubCommandsMock).subscribe(eq("cache-invalidation.v1"), any(Consumer.class));
    }

    @Test
    void shouldNotSubscribeWhenDisabled() {
        when(propertiesMock.enabled()).thenReturn(false);

        listener.subscribe();

        verify(redisDataSourceMock, never()).pubsub(CacheInvalidationEvent.class);
    }

    @Test
    void shouldInvalidateCachesOnCedearPriceUpdatedFromCedearsService() {
        var event = CacheInvalidationEvent.of(
                CacheEventConstants.CEDEAR_PRICE_UPDATED_EVENT,
                CacheEventConstants.CEDEARS_SERVICE_SOURCE
        );

        listener.handleEvent(event);

        verify(cacheServiceMock).invalidateCachesOnCedearPriceUpdate();
    }

    @Test
    void shouldIgnoreCedearPriceUpdatedFromDifferentSource() {
        var event = CacheInvalidationEvent.of(
                CacheEventConstants.CEDEAR_PRICE_UPDATED_EVENT,
                "ld-cedears-balance-tracker"
        );

        listener.handleEvent(event);

        verify(cacheServiceMock, never()).invalidateCachesOnCedearPriceUpdate();
    }

    @Test
    void shouldIgnoreUnknownEvent() {
        var event = new CacheInvalidationEvent(
                "UnknownEvent",
                "ld-cedears-service",
                UUID.randomUUID(),
                Instant.now()
        );

        listener.handleEvent(event);

        verify(cacheServiceMock, never()).invalidateCachesOnCedearPriceUpdate();
    }

    @Test
    void shouldIgnoreNullEvent() {
        listener.handleEvent(null);

        verify(cacheServiceMock, never()).invalidateCachesOnCedearPriceUpdate();
    }

    @Test
    void shouldIgnoreCedearBoughtEvent() {
        var event = CacheInvalidationEvent.of(
                CacheEventConstants.CEDEAR_BOUGHT_EVENT,
                "ld-cedears-balance-tracker"
        );

        listener.handleEvent(event);

        verify(cacheServiceMock, never()).invalidateCachesOnCedearPriceUpdate();
    }

    @Test
    void shouldInvalidateCclCacheOnCclPriceUpdatedFromCedearsService() {
        var event = CacheInvalidationEvent.of(
                CacheEventConstants.CCL_PRICE_UPDATED_EVENT,
                CacheEventConstants.CEDEARS_SERVICE_SOURCE
        );

        listener.handleEvent(event);

        verify(cacheServiceMock).invalidateCachesOnCclPriceUpdate();
        verify(cacheServiceMock, never()).invalidateCachesOnCedearPriceUpdate();
    }

    @Test
    void shouldIgnoreCclPriceUpdatedFromDifferentSource() {
        var event = CacheInvalidationEvent.of(
                CacheEventConstants.CCL_PRICE_UPDATED_EVENT,
                "ld-cedears-balance-tracker"
        );

        listener.handleEvent(event);

        verify(cacheServiceMock, never()).invalidateCachesOnCclPriceUpdate();
        verify(cacheServiceMock, never()).invalidateCachesOnCedearPriceUpdate();
    }
}
