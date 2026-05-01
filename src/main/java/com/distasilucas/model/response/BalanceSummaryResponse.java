package com.distasilucas.model.response;

import com.distasilucas.model.response.insights.LastDayPercentageChange;

import java.math.BigDecimal;

public record BalanceSummaryResponse(
        TotalBalanceResponse totalBalance,
        LastDayPercentageChange lastDayChange
) {

    public static BalanceSummaryResponse zero() {
        return new BalanceSummaryResponse(
                new TotalBalanceResponse(BigDecimal.ZERO, BigDecimal.ZERO),
                new LastDayPercentageChange(BigDecimal.ZERO, BigDecimal.ZERO)
        );
    }
}

