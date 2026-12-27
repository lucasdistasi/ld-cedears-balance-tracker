package com.distasilucas.model.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record BrokerRequest(
        @NotEmpty(message = "Broker name must not be empty")
        @Size(min = 1, max = 32, message = "Broker name must be between {min} and {max} characters")
        String name
) {
}
