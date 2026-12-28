package com.distasilucas.model.response.insights;

import java.util.UUID;

public record BrokerHolding(
        UUID brokerId,
        String name,
        Long quantity,
        Balance balance,
        double percentage
) {
}
