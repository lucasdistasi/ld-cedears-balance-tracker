package com.distasilucas.model.response.insights;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InsightsResponseTest {

    @Test
    void shouldKeepBigDecimalValuesInTopCedearResponse() {
        var response = new TopCedearResponse("SPY", new BigDecimal("123.4500"), new BigDecimal("12.34").doubleValue());

        assertEquals("SPY", response.ticker());
        assertEquals(new BigDecimal("123.4500"), response.balance());
        assertEquals(12.34, response.percentage());
    }

    @Test
    void shouldAllowNullBalanceInTopCedearResponse() {
        var response = new TopCedearResponse("SPY", null, 0.0);

        assertNull(response.balance());
        assertEquals(0.0, response.percentage());
    }

    @Test
    void shouldKeepBigDecimalValuesForBrokerBalanceResponse() {
        var response = new BrokerBalanceResponse(
                "Balanz",
                new Balance(new BigDecimal("123.4500"), new BigDecimal("12.3400")),
                new PercentageAllocation(12.34, 56.78)
        );

        assertEquals("Balanz", response.name());
        assertEquals(new Balance(new BigDecimal("123.4500"), new BigDecimal("12.3400")), response.balance());
        assertEquals(new PercentageAllocation(12.34, 56.78), response.percentage());
    }
}
