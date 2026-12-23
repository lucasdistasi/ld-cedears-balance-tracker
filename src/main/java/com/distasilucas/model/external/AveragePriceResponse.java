package com.distasilucas.model.external;

import java.math.BigDecimal;

public record AveragePriceResponse(
        BigDecimal ars,
        BigDecimal usd
) {
}
