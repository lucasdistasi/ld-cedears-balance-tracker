package com.distasilucas.model.event;

import com.distasilucas.constants.CacheEventConstants;

public enum CacheInvalidationTrigger {

    BROKER_SAVED(null),
    BROKER_MUTATED(null),
    CEDEAR_BOUGHT(CacheEventConstants.CEDEAR_BOUGHT_EVENT),
    CEDEAR_SOLD(CacheEventConstants.CEDEAR_SOLD_EVENT),
    DATE_BALANCE_UPDATED(CacheEventConstants.DAILY_BALANCE_UPDATED_EVENT);

    private final String crossServiceEventType;

    CacheInvalidationTrigger(String crossServiceEventType) {
        this.crossServiceEventType = crossServiceEventType;
    }

    public String crossServiceEventType() {
        return crossServiceEventType;
    }
}
