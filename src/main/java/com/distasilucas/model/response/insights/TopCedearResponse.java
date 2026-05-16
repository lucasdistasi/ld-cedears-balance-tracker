package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record TopCedearResponse(
        String ticker,
        String balance,
        double percentage
) {

    public TopCedearResponse(String ticker, BigDecimal balance, BigDecimal percentage) {
        this(ticker, balance.toPlainString(), percentage.doubleValue());
    }
}

