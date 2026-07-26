package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record Balance(
        String ars,
        String usd
) {

    public Balance(BigDecimal ars, BigDecimal usd) {
        this(ars != null ? ars.toPlainString() : null, usd != null ? usd.toPlainString() : null);
    }
}
