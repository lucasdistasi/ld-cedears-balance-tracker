package com.distasilucas.model.response.insights;

public record BrokerCedearHolding(
        String ticker,
        Long quantity,
        Balance balance,
        PercentageAllocation percentageAllocation
) {
}
