package com.distasilucas.model.request;

import com.distasilucas.entity.BrokerEntity;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record BrokerRequest(
        @NotEmpty(message = "Broker name must not be empty")
        @Size(min = 1, max = 32, message = "Broker name must be between {min} and {max} characters")
        String name
) {

    public BrokerEntity toNewEntity() {
        return new BrokerEntity(name);
    }

    public BrokerEntity toUpdatedEntity(UUID id) {
        return new BrokerEntity(id, name);
    }
}
