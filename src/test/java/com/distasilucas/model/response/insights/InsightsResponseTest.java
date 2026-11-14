package com.distasilucas.model.response.insights;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InsightsResponseTest {

    @Test
    void shouldConvertBigDecimalValuesForTopCedearResponse() {
        var response = new TopCedearResponse("SPY", new BigDecimal("123.4500"), new BigDecimal("12.34"));

        assertEquals("SPY", response.ticker());
        assertEquals("123.4500", response.balance());
        assertEquals(12.34, response.percentage());
    }

    @Test
    void shouldHandleNullBigDecimalValuesForTopCedearResponse() {
        var response = new TopCedearResponse("SPY", null, null);

        assertNull(response.balance());
        assertEquals(0.0, response.percentage());
    }

    @Test
    void shouldConvertBigDecimalValuesForBrokerBalanceResponse() {
        var response = new BrokerBalanceResponse(
                "Balanz",
                new Balance(new BigDecimal("123.4500"), new BigDecimal("12.3400")),
                new PercentageAllocation(12.34, 56.78)
        );

        assertEquals("Balanz", response.name());
        assertEquals(new Balance("123.4500", "12.3400"), response.balance());
        assertEquals(new PercentageAllocation(12.34, 56.78), response.percentage());
    }

    @Test
    void shouldHandleNullBigDecimalValuesForBrokerBalanceResponse() {
        var response = new BrokerBalanceResponse("Balanz", null, null);

        assertNull(response.balance());
        assertNull(response.percentage());
    }
}
