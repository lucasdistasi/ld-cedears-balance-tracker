package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record NetChange(
        String ars,
        String usd
) {

    public NetChange(BigDecimal ars, BigDecimal usd) {
        this(ars.toPlainString(), usd.toPlainString());
    }
}