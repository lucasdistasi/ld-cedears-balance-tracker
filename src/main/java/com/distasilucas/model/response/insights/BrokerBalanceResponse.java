package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record BrokerBalanceResponse(
        String name,
        String balance,
        double percentage
) {
    public BrokerBalanceResponse(String name, BigDecimal balance, BigDecimal percentage) {
        this(name, balance.toPlainString(), percentage.doubleValue());
    }
}
