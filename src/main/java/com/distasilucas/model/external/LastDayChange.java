package com.distasilucas.model.external;

import java.math.BigDecimal;

public record LastDayChange(
        BigDecimal ars,
        BigDecimal usd
) {
}
