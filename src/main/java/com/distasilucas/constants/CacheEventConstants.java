package com.distasilucas.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CacheEventConstants {

    public static final String CEDEARS_SERVICE_SOURCE = "ld-cedears-service";

    // Redis Listener
    public static final String CEDEAR_PRICE_UPDATED_EVENT = "CedearPriceUpdated";
    public static final String CCL_PRICE_UPDATED_EVENT = "CclPriceUpdated";

    // Redis Publisher
    public static final String CEDEAR_BOUGHT_EVENT = "CedearBought";
    public static final String CEDEAR_SOLD_EVENT = "CedearSold";
    public static final String DAILY_BALANCE_UPDATED_EVENT = "DailyBalanceUpdated";
}
