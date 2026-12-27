package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.LastDayChange;
import com.distasilucas.model.external.Price;
import com.distasilucas.model.Broker;
import com.distasilucas.model.request.BrokerRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.UUID;

public class TestUtils {

    public static final UUID BROKER_ID = UUID.fromString("b1767d88-1f8f-4245-87fc-ac10cb2ffb6c");
    public static final UUID CEDEAR_ID = UUID.fromString("1733baaf-f676-48b1-b7a0-5f6597e1ba7e");

    public static CedearClientResponse cedear() {
        return new CedearClientResponse(
                "SPY",
                "SPDR S&P 500 ETF Trust",
                new Price(new BigDecimal("50000"), new BigDecimal("33")),
                new LastDayChange(new BigDecimal("1.25"), new BigDecimal("0.75")),
                20L,
                "RAVA",
                LocalDateTime.of(2025, Month.SEPTEMBER, 26, 16, 0, 0)
        );
    }

    public static CedearClientResponse aaplCedear() {
        return new CedearClientResponse(
                "AAPL",
                "Apple Inc.",
                new Price(new BigDecimal("158000"), new BigDecimal("131.60")),
                new LastDayChange(new BigDecimal("0.85"), new BigDecimal("0.40")),
                10L,
                "RAVA",
                LocalDateTime.of(2025, Month.SEPTEMBER, 26, 16, 0, 0)
        );
    }

    public static CedearEntity cedearEntity() {
        return new CedearEntity(
                UUID.fromString("1733baaf-f676-48b1-b7a0-5f6597e1ba7e"),
                "SPY",
                20L,
                brokerEntity()
        );
    }

    public static BrokerEntity brokerEntity() {
        return new BrokerEntity(
                UUID.fromString("b1767d88-1f8f-4245-87fc-ac10cb2ffb6c"),
                "Balanz"
        );
    }

    public static Broker broker() {
        return new Broker(
                UUID.fromString("b1767d88-1f8f-4245-87fc-ac10cb2ffb6c"),
                "Balanz"
        );
    }

    public static BrokerRequest brokerRequest() {
        return new BrokerRequest("Balanz");
    }

    public static DateBalanceEntity dateBalanceEntity() {
        return new DateBalanceEntity(
                UUID.fromString("3252afdd-cb75-45bd-854f-8cbf7088af59"),
                new BigDecimal("78500"),
                new BigDecimal("54.89"),
                LocalDate.of(2025, Month.OCTOBER, 14)
        );
    }
}
