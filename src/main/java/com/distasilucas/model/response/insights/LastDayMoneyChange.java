package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record LastDayMoneyChange(
        String ars,
        String usd
) {

    public LastDayMoneyChange(BigDecimal ars, BigDecimal usd) {
        this(ars.toPlainString(), usd.toPlainString());
    }
}

