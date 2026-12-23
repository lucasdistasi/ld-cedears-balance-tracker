package com.distasilucas.model.response.insights;

import com.distasilucas.serialization.NormalizedBigDecimal;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

public record NetChange(
        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "-26735")
        BigDecimal ars,

        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "37.75")
        BigDecimal usd
) {
}
