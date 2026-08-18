package com.distasilucas.model.request;

import com.distasilucas.model.TransactionEvent;
import com.distasilucas.model.TransactionType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public record TransactionRequest(
        @NotBlank(message = "Ticker cannot be blank")
        @Size(min = 1, max = 12, message = "Ticker must contain between {min} and {max} characters")
        @Pattern(regexp = "^[A-Za-z0-9.\\-]+$", message = "Ticker must contain only letters, numbers, dots or dashes")
        String ticker,

        @NotNull(message = "Quantity cannot be null")
        @Positive(message = "Quantity must be a positive number")
        @Digits(integer = 12, fraction = 0, message = "Quantity must have at most {integer} digits")
        Long quantity,

        @NotNull(message = "Transaction type cannot be null")
        TransactionType type,

        @NotNull(message = "Subtotal cannot be null")
        @DecimalMin(value = "0.01", message = "Subtotal must be at least 0.01")
        @Digits(integer = 12, fraction = 2, message = "Subtotal must have at most {integer} integer digits and {fraction} fraction digits")
        BigDecimal subtotal,

        Map<String, BigDecimal> taxes,

        @NotNull(message = "CCL cannot be null")
        @DecimalMin(value = "1.00", message = "CCL must be greater than 1.00")
        @Digits(integer = 8, fraction = 4, message = "CCL must have at most {integer} integer digits and {fraction} fraction digits")
        BigDecimal ccl,

        @NotNull(message = "Broker ID cannot be null")
        UUID brokerId,

        @NotNull(message = "Date cannot be null")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDateTime date
) {

    public TransactionRequest {
        if (ticker != null) {
            ticker = ticker.toUpperCase(Locale.ROOT);
        }
    }

    @AssertTrue(message = "All tax values must be positive")
    public boolean isTaxesValid() {
        return taxes == null || taxes.values().stream().allMatch(v -> v != null && v.compareTo(BigDecimal.ZERO) > 0);
    }

    @AssertTrue(message = "Each tax value must have at most 12 integer digits and 2 fraction digits")
    public boolean isTaxesDigitsValid() {
        if (taxes == null) return true;

        return taxes.values().stream().allMatch(v -> {
            if (v == null) return false;
            var plain = v.abs().stripTrailingZeros().toPlainString();
            var dotIndex = plain.indexOf('.');
            var integerPartLength = dotIndex == -1 ? plain.length() : dotIndex;
            var fractionPartLength = dotIndex == -1 ? 0 : plain.length() - dotIndex - 1;
            return integerPartLength <= 12 && fractionPartLength <= 2;
        });
    }

    public TransactionEvent toTransactionEvent(String brokerName) {
        var unitPrice = subtotal.divide(BigDecimal.valueOf(quantity), 6, RoundingMode.HALF_UP);

        return new TransactionEvent(
                UUID.randomUUID().toString(),
                ticker,
                quantity,
                type,
                unitPrice,
                ccl,
                taxes,
                brokerName,
                date
        );
    }
}
