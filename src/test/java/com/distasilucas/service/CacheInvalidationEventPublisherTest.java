package com.distasilucas.service;

import com.distasilucas.constants.CacheEventConstants;
import com.distasilucas.model.event.CacheInvalidationEvent;
import jakarta.enterprise.event.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CacheInvalidationEventPublisherTest {

    @Mock
    private Event<CacheInvalidationEvent> eventMock;

    private CacheInvalidationEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new CacheInvalidationEventPublisher(eventMock, "ld-cedears-balance-tracker");
    }

    @Test
    void shouldFireCedearBoughtEventWithCorrectPayload() {
        publisher.fire(CacheEventConstants.CEDEAR_AGGREGATE, "SPY_uuid", CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        var captor = ArgumentCaptor.forClass(CacheInvalidationEvent.class);
        verify(eventMock).fire(captor.capture());

        var event = captor.getValue();
        assertEquals(CacheEventConstants.CEDEAR_BOUGHT_EVENT, event.eventType());
        assertEquals(CacheEventConstants.CEDEAR_AGGREGATE, event.aggregateType());
        assertEquals("SPY_uuid", event.aggregateId());
        assertEquals("ld-cedears-balance-tracker", event.source());
        assertNotNull(event.eventId());
        assertNotNull(event.occurredAt());
    }

    @Test
    void shouldFireCedearSoldEventWithCorrectPayload() {
        publisher.fire(CacheEventConstants.CEDEAR_AGGREGATE, "SPY_uuid", CacheEventConstants.CEDEAR_SOLD_EVENT);

        var captor = ArgumentCaptor.forClass(CacheInvalidationEvent.class);
        verify(eventMock).fire(captor.capture());

        var event = captor.getValue();
        assertEquals(CacheEventConstants.CEDEAR_SOLD_EVENT, event.eventType());
        assertEquals(CacheEventConstants.CEDEAR_AGGREGATE, event.aggregateType());
        assertEquals("SPY_uuid", event.aggregateId());
        assertEquals("ld-cedears-balance-tracker", event.source());
        assertNotNull(event.eventId());
        assertNotNull(event.occurredAt());
    }
}
