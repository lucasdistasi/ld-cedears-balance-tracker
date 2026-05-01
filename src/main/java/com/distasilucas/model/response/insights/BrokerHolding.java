package com.distasilucas.model.response.insights;

public record BrokerHolding(
        String name,
        Long quantity,
        Balance balance,
        double percentage
) {
}

