package com.distasilucas.model.event;

import java.util.Objects;
import java.util.UUID;

public record CacheInvalidationTriggerEvent(
        CacheInvalidationTrigger trigger,
        UUID brokerId,
        String ticker
) {

    public CacheInvalidationTriggerEvent {
        Objects.requireNonNull(trigger, "trigger cannot be null");
        validate(trigger, brokerId, ticker);
    }

    private static void validate(CacheInvalidationTrigger trigger, UUID brokerId, String ticker) {
        switch (trigger) {
            case BROKER_SAVED, DATE_BALANCE_UPDATED -> {
                requireNull(brokerId, "brokerId", trigger);
                requireNull(ticker, "ticker", trigger);
            }
            case BROKER_MUTATED -> {
                Objects.requireNonNull(brokerId, "brokerId required for " + trigger);
                requireNull(ticker, "ticker", trigger);
            }
            case CEDEAR_BOUGHT, CEDEAR_SOLD -> {
                Objects.requireNonNull(ticker, "ticker required for " + trigger);
                requireNull(brokerId, "brokerId", trigger);
            }
        }
    }

    private static void requireNull(Object value, String fieldName, CacheInvalidationTrigger trigger) {
        if (value != null) {
            throw new IllegalArgumentException(fieldName + " must be null for " + trigger);
        }
    }

    public static CacheInvalidationTriggerEvent brokerSaved() {
        return new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.BROKER_SAVED, null, null);
    }

    public static CacheInvalidationTriggerEvent brokerMutated(UUID brokerId) {
        return new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.BROKER_MUTATED, brokerId, null);
    }

    public static CacheInvalidationTriggerEvent cedearBought(String ticker) {
        return new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.CEDEAR_BOUGHT, null, ticker);
    }

    public static CacheInvalidationTriggerEvent cedearSold(String ticker) {
        return new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.CEDEAR_SOLD, null, ticker);
    }

    public static CacheInvalidationTriggerEvent dateBalanceUpdated() {
        return new CacheInvalidationTriggerEvent(CacheInvalidationTrigger.DATE_BALANCE_UPDATED, null, null);
    }
}
