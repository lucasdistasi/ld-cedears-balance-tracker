package com.distasilucas.model.response.insights;

import com.distasilucas.serialization.NormalizedBigDecimal;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

public record HistoricalBalanceResponse(
        List<DateBalanceEntry> balances,
        BalanceChange change,
        PriceDifference priceDifference
) {

    public record DateBalanceEntry(
            String date,
            Balance balance
    ) {
    }

    public record BalanceChange(
            double arsChange,
            double usdChange
    ) {
    }

    public record PriceDifference(
            @NormalizedBigDecimal
            @Schema(type = SchemaType.STRING, examples = "230.75")
            BigDecimal arsDifference,

            @NormalizedBigDecimal
            @Schema(type = SchemaType.STRING, examples = "2.31")
            BigDecimal usdDifference
    ) {
    }
}
