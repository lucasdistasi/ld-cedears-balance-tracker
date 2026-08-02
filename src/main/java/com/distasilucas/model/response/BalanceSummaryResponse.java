package com.distasilucas.model.response;

import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.NetChange;
import com.distasilucas.model.response.insights.PercentageChange;

import java.math.BigDecimal;

public record BalanceSummaryResponse(
        Balance balance,
        NetChange netChange24h,
        PercentageChange percentChange24h
) {

    public static BalanceSummaryResponse zero() {
        return new BalanceSummaryResponse(
                new Balance(BigDecimal.ZERO, BigDecimal.ZERO),
                new NetChange(BigDecimal.ZERO, BigDecimal.ZERO),
                new PercentageChange(BigDecimal.ZERO, BigDecimal.ZERO)
        );
    }
}