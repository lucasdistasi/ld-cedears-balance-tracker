package com.distasilucas.model.external;

import java.math.BigDecimal;

public record CedearSummaryResponse(
        String ticker,
        BigDecimal price,
        BigDecimal percentageLastDayChange,
        BigDecimal netLastDayChange
) {
}

