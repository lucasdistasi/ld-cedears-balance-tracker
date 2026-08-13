package com.distasilucas.service;

import com.distasilucas.config.RedisCacheInvalidationProperties;
import com.distasilucas.constants.CacheEventConstants;
import com.distasilucas.model.event.CacheInvalidationEvent;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.pubsub.PubSubCommands;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisCacheInvalidationPublisherTest {

    @Mock
    private RedisDataSource redisDataSourceMock;

    @Mock
    private PubSubCommands<CacheInvalidationEvent> pubSubCommandsMock;

    @Mock
    private RedisCacheInvalidationProperties propertiesMock;

    private RedisCacheInvalidationPublisher publisher;

    @BeforeEach
    void setUp() {
        lenient().when(propertiesMock.enabled()).thenReturn(true);
        lenient().when(propertiesMock.channel()).thenReturn("cache-invalidation.v1");
        lenient().when(redisDataSourceMock.pubsub(CacheInvalidationEvent.class)).thenReturn(pubSubCommandsMock);

        publisher = new RedisCacheInvalidationPublisher(redisDataSourceMock, propertiesMock);
        publisher.init();
    }

    @Test
    void shouldPublishEventToConfiguredChannel() {
        var event = CacheInvalidationEvent.of(
                CacheEventConstants.CEDEAR_PRICE_UPDATED_EVENT,
                CacheEventConstants.CEDEAR_AGGREGATE,
                "",
                "ld-cedears-service"
        );

        publisher.onCacheInvalidationEvent(event);

        ArgumentCaptor<CacheInvalidationEvent> captor = ArgumentCaptor.forClass(CacheInvalidationEvent.class);
        verify(pubSubCommandsMock).publish(eq("cache-invalidation.v1"), captor.capture());
        assertEquals(CacheEventConstants.CEDEAR_PRICE_UPDATED_EVENT, captor.getValue().eventType());
    }

    @Test
    void shouldNotPublishWhenDisabled() {
        when(propertiesMock.enabled()).thenReturn(false);

        var disabledPublisher = new RedisCacheInvalidationPublisher(redisDataSourceMock, propertiesMock);
        disabledPublisher.init();

        var event = CacheInvalidationEvent.of(
                CacheEventConstants.CEDEAR_PRICE_UPDATED_EVENT,
                CacheEventConstants.CEDEAR_AGGREGATE,
                "",
                "ld-cedears-service"
        );

        disabledPublisher.onCacheInvalidationEvent(event);

        verify(pubSubCommandsMock, never()).publish(eq("cache-invalidation.v1"), any());
    }
}