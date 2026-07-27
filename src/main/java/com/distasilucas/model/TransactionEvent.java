package com.distasilucas.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public record TransactionEvent(
        String idempotencyKey,
        String ticker,
        Long quantity,
        TransactionType transactionType,
        BigDecimal unitPrice,
        BigDecimal ccl,
        Map<String, BigDecimal> taxes,
        String broker,
        LocalDateTime date
) {
}
