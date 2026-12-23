package com.distasilucas.model.response.insights;

import com.distasilucas.serialization.NormalizedBigDecimal;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

public record HistoricalAveragePrice(
        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "45000", nullable = true)
        BigDecimal ars,

        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "30.5", nullable = true)
        BigDecimal usd
) {
}
