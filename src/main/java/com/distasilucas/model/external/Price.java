package com.distasilucas.model.external;

import java.math.BigDecimal;

public record Price(
        BigDecimal ars,
        BigDecimal usd
) {
}
