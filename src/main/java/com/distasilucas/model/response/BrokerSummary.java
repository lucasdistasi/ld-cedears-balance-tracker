package com.distasilucas.model.response;

import java.util.UUID;

public record BrokerSummary(
        UUID id,
        String name
) {
}
