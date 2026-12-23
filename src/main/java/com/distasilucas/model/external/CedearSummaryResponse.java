package com.distasilucas.model.external;

import com.distasilucas.serialization.NormalizedBigDecimal;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

public record CedearSummaryResponse(
        String ticker,

        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "50000", nullable = true)
        BigDecimal price,
        BigDecimal percentageLastDayChange,

        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "625", nullable = true)
        BigDecimal netLastDayChange
) {
}

