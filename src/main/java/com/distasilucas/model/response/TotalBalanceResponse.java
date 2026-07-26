package com.distasilucas.model.response;

import java.math.BigDecimal;

public record TotalBalanceResponse(
        String ars,
        String usd
) {

    public TotalBalanceResponse(BigDecimal ars, BigDecimal usd) {
        this(ars != null ? ars.toPlainString() : null, usd != null ? usd.toPlainString() : null);
    }
}

