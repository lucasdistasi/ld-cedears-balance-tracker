package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record PercentageChange(
        double ars,
        double usd
) {

    public PercentageChange(BigDecimal ars, BigDecimal usd) {
        this(ars != null ? ars.doubleValue() : 0.0, usd != null ? usd.doubleValue() : 0.0);
    }
}
