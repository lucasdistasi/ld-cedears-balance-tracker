package com.distasilucas.model.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CacheInvalidationTriggerEventTest {

    @Test
    void shouldExposeTriggerViaAccessor() {
        var event = CacheInvalidationTriggerEvent.brokerSaved();

        assertSame(CacheInvalidationTrigger.BROKER_SAVED, event.trigger());
    }

    @Test
    void brokerSavedShouldHaveNullPayloadFields() {
        var event = CacheInvalidationTriggerEvent.brokerSaved();

        assertNull(event.brokerId());
        assertNull(event.ticker());
    }

    @Test
    void brokerMutatedShouldCarryBrokerIdAndNullTicker() {
        var brokerId = UUID.randomUUID();
        var event = CacheInvalidationTriggerEvent.brokerMutated(brokerId);

        assertSame(CacheInvalidationTrigger.BROKER_MUTATED, event.trigger());
        assertEquals(brokerId, event.brokerId());
        assertNull(event.ticker());
    }

    @Test
    void cedearBoughtShouldCarryTickerAndNullBrokerId() {
        var event = CacheInvalidationTriggerEvent.cedearBought("SPY");

        assertSame(CacheInvalidationTrigger.CEDEAR_BOUGHT, event.trigger());
        assertNull(event.brokerId());
        assertEquals("SPY", event.ticker());
    }

    @Test
    void cedearSoldShouldCarryTickerAndNullBrokerId() {
        var event = CacheInvalidationTriggerEvent.cedearSold("AAPL");

        assertSame(CacheInvalidationTrigger.CEDEAR_SOLD, event.trigger());
        assertNull(event.brokerId());
        assertEquals("AAPL", event.ticker());
    }

    @Test
    void dateBalanceUpdatedShouldHaveNullPayloadFields() {
        var event = CacheInvalidationTriggerEvent.dateBalanceUpdated();

        assertSame(CacheInvalidationTrigger.DATE_BALANCE_UPDATED, event.trigger());
        assertNull(event.brokerId());
        assertNull(event.ticker());
    }

    @Test
    void shouldRejectNullTrigger() {
        assertThrows(NullPointerException.class,
                () -> new CacheInvalidationTriggerEvent(null, null, null));
    }

    @Test
    void shouldRejectBrokerIdForBrokerSaved() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.BROKER_SAVED, UUID.randomUUID(), null));

        assertEquals("brokerId must be null for BROKER_SAVED", ex.getMessage());
    }

    @Test
    void shouldRejectTickerForBrokerSaved() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.BROKER_SAVED, null, "SPY"));

        assertEquals("ticker must be null for BROKER_SAVED", ex.getMessage());
    }

    @Test
    void shouldRejectBrokerIdForDateBalanceUpdated() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.DATE_BALANCE_UPDATED, UUID.randomUUID(), null));

        assertEquals("brokerId must be null for DATE_BALANCE_UPDATED", ex.getMessage());
    }

    @Test
    void shouldRejectTickerForDateBalanceUpdated() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.DATE_BALANCE_UPDATED, null, "SPY"));

        assertEquals("ticker must be null for DATE_BALANCE_UPDATED", ex.getMessage());
    }

    @Test
    void shouldRejectNullBrokerIdForBrokerMutated() {
        var ex = assertThrows(NullPointerException.class,
                () -> new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.BROKER_MUTATED, null, null));

        assertNotNull(ex.getMessage());
    }

    @Test
    void shouldRejectTickerForBrokerMutated() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.BROKER_MUTATED, UUID.randomUUID(), "SPY"));

        assertEquals("ticker must be null for BROKER_MUTATED", ex.getMessage());
    }

    @Test
    void shouldRejectNullTickerForCedearBought() {
        assertThrows(NullPointerException.class, () -> CacheInvalidationTriggerEvent.cedearBought(null));
    }

    @Test
    void shouldRejectNullTickerForCedearSold() {
        assertThrows(NullPointerException.class, () -> CacheInvalidationTriggerEvent.cedearSold(null));
    }

    @Test
    void shouldRejectBrokerIdForCedearBought() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.CEDEAR_BOUGHT, UUID.randomUUID(), "SPY"));

        assertEquals("brokerId must be null for CEDEAR_BOUGHT", ex.getMessage());
    }

    @Test
    void shouldRejectBrokerIdForCedearSold() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.CEDEAR_SOLD, UUID.randomUUID(), "SPY"));

        assertEquals("brokerId must be null for CEDEAR_SOLD", ex.getMessage());
    }

    @ParameterizedTest
    @EnumSource(value = CacheInvalidationTrigger.class, names = {"BROKER_SAVED", "BROKER_MUTATED"})
    void shouldReturnNullCrossServiceEventTypeForLocalOnlyTriggers(CacheInvalidationTrigger trigger) {
        assertNull(trigger.crossServiceEventType());
    }

    @Test
    void cedearBoughtShouldMapToCedearBoughtEvent() {
        assertEquals("CedearBought", CacheInvalidationTrigger.CEDEAR_BOUGHT.crossServiceEventType());
    }

    @Test
    void cedearSoldShouldMapToCedearSoldEvent() {
        assertEquals("CedearSold", CacheInvalidationTrigger.CEDEAR_SOLD.crossServiceEventType());
    }

    @Test
    void dateBalanceUpdatedShouldMapToDailyBalanceUpdatedEvent() {
        assertEquals("DailyBalanceUpdated", CacheInvalidationTrigger.DATE_BALANCE_UPDATED.crossServiceEventType());
    }
}
