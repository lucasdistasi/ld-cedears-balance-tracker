package com.distasilucas.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CacheEventConstants {

    public static final String CEDEAR_AGGREGATE = "Cedear";

    public static final String CEDEAR_PRICE_UPDATED_EVENT = "CedearPriceUpdated";
    public static final String CEDEAR_BOUGHT_EVENT = "CedearBought";
    public static final String CEDEAR_SOLD_EVENT = "CedearSold";
}