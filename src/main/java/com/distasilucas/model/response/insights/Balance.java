package com.distasilucas.model.response.insights;

import com.distasilucas.serialization.NormalizedBigDecimal;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

public record Balance(
        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "1500000", nullable = true)
        BigDecimal ars,

        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "1250", nullable = true)
        BigDecimal usd
) {
}
