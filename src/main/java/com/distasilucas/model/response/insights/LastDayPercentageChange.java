package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record LastDayPercentageChange(
        double ars,
        double usd
) {

    public LastDayPercentageChange(BigDecimal ars, BigDecimal usd) {
        this(ars != null ? ars.doubleValue() : 0.0, usd != null ? usd.doubleValue() : 0.0);
    }
}
