package com.distasilucas.model.response.insights;

import com.distasilucas.serialization.NormalizedBigDecimal;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

public record HistoricalPnlByCurrency(
        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "3000", nullable = true)
        BigDecimal realizedNet,
        String realizedPct,

        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "5000", nullable = true)
        BigDecimal unrealizedNet,
        String unrealizedPct
) {
}
