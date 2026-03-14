package com.distasilucas.model.request;

import com.distasilucas.model.TransactionEvent;
import com.distasilucas.model.TransactionType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public record TransactionRequest(
        @NotBlank(message = "Ticker cannot be blank")
        @Size(min = 1, max = 12, message = "Ticker must contain between {min} and {max} characters")
        @Pattern(regexp = "^[A-Za-z0-9.\\-]+$", message = "Ticker must contain only letters, numbers, dots or dashes")
        String ticker,

        @NotNull(message = "Quantity cannot be null")
        @Positive(message = "Quantity must be a positive number")
        Long quantity,

        @NotNull(message = "Transaction type cannot be null")
        TransactionType type,

        @NotNull(message = "Subtotal cannot be null")
        @DecimalMin(value = "0.01", message = "Subtotal must be at least 0.01")
        BigDecimal subtotal,

        Map<String, BigDecimal> taxes,

        @NotNull(message = "Broker ID cannot be null")
        UUID brokerId,

        @NotNull(message = "Date cannot be null")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDateTime date
) {

    @AssertTrue(message = "All tax values must be positive")
    public boolean isTaxesValid() {
        return taxes == null || taxes.values().stream().allMatch(v -> v != null && v.compareTo(BigDecimal.ZERO) > 0);
    }

    public TransactionEvent toTransactionEvent(String brokerName) {
        return new TransactionEvent(ticker, quantity, type, subtotal, taxes, brokerName, date);
    }
}
