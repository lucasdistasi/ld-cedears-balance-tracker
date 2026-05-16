package com.distasilucas.util;

import com.distasilucas.exception.ApiException;
import com.distasilucas.model.Currency;
import com.distasilucas.model.DateRange;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EnumParserTest {

    @ParameterizedTest
    @EnumSource(Currency.class)
    void shouldParseAllCurrencyValues(Currency currency) {
        var result = EnumParser.parse(currency.name(), Currency.class);

        assertEquals(currency, result);
    }

    @ParameterizedTest
    @EnumSource(DateRange.class)
    void shouldParseAllDateRangeValues(DateRange dateRange) {
        var result = EnumParser.parse(dateRange.name(), DateRange.class);

        assertEquals(dateRange, result);
    }

    @ParameterizedTest
    @ValueSource(strings = {"INVALID", "TEST", "123"})
    void shouldThrowApiExceptionForInvalidCurrencyValues(String value) {
        var exception = assertThrows(
                ApiException.class,
                () -> EnumParser.parse(value, Currency.class)
        );

        assertEquals(
                "Invalid value '%s'. Allowed values: [ARS, USD]".formatted(value),
                exception.getMessage()
        );
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"INVALID", "LAST_YEAR", "RANDOM"})
    void shouldThrowApiExceptionForInvalidDateRangeValues(String value) {
        var exception = assertThrows(
                ApiException.class,
                () -> EnumParser.parse(value, DateRange.class)
        );

        assertEquals(
                "Invalid value '%s'. Allowed values: [LAST_DAY, THREE_DAYS, ONE_WEEK, ONE_MONTH, THREE_MONTHS, SIX_MONTHS, ONE_YEAR, ALL]".formatted(value),
                exception.getMessage()
        );
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
    }
}