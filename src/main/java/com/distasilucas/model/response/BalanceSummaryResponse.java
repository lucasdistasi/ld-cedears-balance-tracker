package com.distasilucas.model.response;

import com.distasilucas.model.response.insights.LastDayMoneyChange;
import com.distasilucas.model.response.insights.LastDayPercentageChange;

import java.math.BigDecimal;

public record BalanceSummaryResponse(
        TotalBalanceResponse totalBalance,
        LastDayPercentageChange lastDayChange,
        LastDayMoneyChange lastDayMoneyChange
) {

    public static BalanceSummaryResponse zero() {
        return new BalanceSummaryResponse(
                new TotalBalanceResponse(BigDecimal.ZERO, BigDecimal.ZERO),
                new LastDayPercentageChange(BigDecimal.ZERO, BigDecimal.ZERO),
                new LastDayMoneyChange(BigDecimal.ZERO, BigDecimal.ZERO)
        );
    }
}

