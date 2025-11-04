package com.distasilucas.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public record TransactionEvent(
        String ticker,
        Long quantity,
        TransactionType transactionType,
        BigDecimal subTotal,
        Map<String, BigDecimal> taxes,
        String brokerName,
        LocalDateTime date
) {
}
