package com.distasilucas.model.response;

import java.math.BigDecimal;

public record TotalBalanceResponse(
        String ars,
        String usd
) {

    public TotalBalanceResponse(BigDecimal ars, BigDecimal usd) {
        this(ars.toPlainString(), usd.toPlainString());
    }
}

