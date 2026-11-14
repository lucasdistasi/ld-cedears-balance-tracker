package com.distasilucas.model.response.insights;

public record BrokerBalanceResponse(
        String name,
        Balance balance,
        PercentageAllocation percentage
) {
}
