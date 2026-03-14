package com.distasilucas.model.request;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionRequestTest {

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

    private TransactionRequest createRequestWithTaxes(Map<String, BigDecimal> taxes) {
        return new TransactionRequest(
                "TICKER",
                1L,
                com.distasilucas.model.TransactionType.BUY,
                BigDecimal.valueOf(10),
                taxes,
                UUID.randomUUID(),
                LocalDateTime.now()
        );
    }
}