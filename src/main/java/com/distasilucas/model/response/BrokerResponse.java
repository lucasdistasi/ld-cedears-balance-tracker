package com.distasilucas.model.response;

import java.util.UUID;

public record BrokerResponse(
        UUID id,
        String name
) {
}
