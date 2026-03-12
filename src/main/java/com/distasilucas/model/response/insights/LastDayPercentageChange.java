package com.distasilucas.model.response.insights;

import java.math.BigDecimal;

public record LastDayPercentageChange(
        double ars,
        double usd
) {

    public LastDayPercentageChange(BigDecimal ars, BigDecimal usd) {
        this(ars.doubleValue(), usd.doubleValue());
    }
}
