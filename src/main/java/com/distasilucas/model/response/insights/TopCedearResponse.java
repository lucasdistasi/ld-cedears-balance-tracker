package com.distasilucas.model.response.insights;

import com.distasilucas.serialization.NormalizedBigDecimal;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

public record TopCedearResponse(
        String ticker,

        @NormalizedBigDecimal
        @Schema(type = SchemaType.STRING, examples = "1000000")
        BigDecimal balance,
        double percentage
) {
}
