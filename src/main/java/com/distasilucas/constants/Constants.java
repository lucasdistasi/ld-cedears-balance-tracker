package com.distasilucas.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Constants {

    public static final String CEDEAR_NOT_FOUND = "Cedear [%s] not found";
    public static final String BROKER_NOT_FOUND = "Broker with id [%s] not found";

    public static final String FIND_BROKER_BY_ID_CACHE = "find-broker-by-id-cache";
    public static final String FIND_ALL_BROKERS_CACHE = "find-all-brokers-cache";
}
