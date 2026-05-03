package com.distasilucas.model.response.insights;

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
            String arsDifference,
            String usdDifference
    ) {
    }
}