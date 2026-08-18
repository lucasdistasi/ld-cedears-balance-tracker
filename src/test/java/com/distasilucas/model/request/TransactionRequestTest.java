package com.distasilucas.model.request;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.distasilucas.model.TransactionType.BUY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionRequestTest {

    @Test
    void shouldNormalizeTickerToUppercase() {
        var brokerId = UUID.randomUUID();
        var date = LocalDateTime.now();
        var taxes = Map.of("commission", new BigDecimal("1.25"));
        var request = new TransactionRequest(
                "spy",
                1L,
                BUY,
                BigDecimal.TEN,
                taxes,
                new BigDecimal("1550.00"),
                brokerId,
                date
        );

        assertEquals("SPY", request.ticker());
        assertEquals(1L, request.quantity());
        assertEquals(BUY, request.type());
        assertEquals(BigDecimal.TEN, request.subtotal());
        assertEquals(taxes, request.taxes());
        assertEquals(new BigDecimal("1550.00"), request.ccl());
        assertEquals(brokerId, request.brokerId());
        assertEquals(date, request.date());
    }

    @Test
    void shouldReturnTrueWhenTaxesIsNull() {
        var request = createRequestWithTaxes(null);

        assertTrue(request.isTaxesValid());
    }

    @Test
    void shouldReturnTrueWhenTaxesIsEmpty() {
        var request = createRequestWithTaxes(Collections.emptyMap());

        assertTrue(request.isTaxesValid());
    }

    @Test
    void shouldReturnTrueWhenAllTaxValuesArePositive() {
        var taxes = Map.of("tax1", BigDecimal.ONE, "tax2", BigDecimal.TEN);
        var request = createRequestWithTaxes(taxes);

        assertTrue(request.isTaxesValid());
    }

    @Test
    void shouldReturnFalseWhenAnyTaxValueIsZero() {
        var taxes = Map.of("tax1", BigDecimal.ZERO, "tax2", BigDecimal.ONE);
        var request = createRequestWithTaxes(taxes);

        assertFalse(request.isTaxesValid());
    }

    @Test
    void shouldReturnFalseWhenAnyTaxValueIsNegative() {
        var taxes = Map.of("tax1", BigDecimal.valueOf(-1), "tax2", BigDecimal.ONE);
        var request = createRequestWithTaxes(taxes);

        assertFalse(request.isTaxesValid());
    }

    @Test
    void shouldReturnFalseWhenAnyTaxValueIsNull() {
        Map<String, BigDecimal> taxes = new HashMap<>();
        taxes.put("tax1", null);
        taxes.put("tax2", BigDecimal.ONE);
        var request = createRequestWithTaxes(taxes);

        assertFalse(request.isTaxesValid());
    }

    @Test
    void shouldReturnTrueWhenTaxesDigitsIsNull() {
        var request = createRequestWithTaxes(null);

        assertTrue(request.isTaxesDigitsValid());
    }

    @Test
    void shouldReturnTrueWhenTaxesDigitsIsEmpty() {
        var request = createRequestWithTaxes(Collections.emptyMap());

        assertTrue(request.isTaxesDigitsValid());
    }

    @Test
    void shouldReturnTrueWhenTaxesDigitsAreValid() {
        var taxes = Map.of(
                "tax1", new BigDecimal("999999999999"),
                "tax2", new BigDecimal("999999999999.99"),
                "tax3", BigDecimal.ZERO
        );
        var request = createRequestWithTaxes(taxes);

        assertTrue(request.isTaxesDigitsValid());
    }

    @Test
    void shouldReturnFalseWhenTaxesIntegerPartExceedsLimit() {
        var taxes = Map.of("tax1", new BigDecimal("1000000000000"));
        var request = createRequestWithTaxes(taxes);

        assertFalse(request.isTaxesDigitsValid());
    }

    @Test
    void shouldReturnFalseWhenTaxesFractionPartExceedsLimit() {
        var taxes = Map.of("tax1", new BigDecimal("0.001"));
        var request = createRequestWithTaxes(taxes);

        assertFalse(request.isTaxesDigitsValid());
    }

    private TransactionRequest createRequestWithTaxes(Map<String, BigDecimal> taxes) {
        return new TransactionRequest(
                "TICKER",
                1L,
                BUY,
                BigDecimal.valueOf(10),
                taxes,
                new BigDecimal("1550.00"),
                UUID.randomUUID(),
                LocalDateTime.now()
        );
    }
}
