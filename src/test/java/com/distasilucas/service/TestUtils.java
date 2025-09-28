package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.model.external.Cedear;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class TestUtils {

    public static final UUID BROKER_ID = UUID.fromString("b1767d88-1f8f-4245-87fc-ac10cb2ffb6c");

    public static Cedear cedear() {
        return new Cedear(
                "SPY",
                "50000",
                new BigDecimal("1.25"),
                20L,
                "RAVA",
                LocalDateTime.of(2025, 9, 26, 16, 0, 0)
        );
    }

    public static BrokerEntity brokerEntity() {
        return new BrokerEntity(
            UUID.fromString("b1767d88-1f8f-4245-87fc-ac10cb2ffb6c"),
                "BALANZ"
        );
    }
}
