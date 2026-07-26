package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record BrokerBalanceResponse(
        String name,
        String balance,
        double percentage
) {
    public BrokerBalanceResponse(String name, BigDecimal balance, BigDecimal percentage) {
        this(name, balance != null ? balance.toPlainString() : null, percentage != null ? percentage.doubleValue() : 0.0);
    }
}
