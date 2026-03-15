package com.distasilucas.model.external;

import java.math.BigDecimal;

public record CedearPriceResponse(
        BigDecimal ars,
        BigDecimal usd
) {
}
