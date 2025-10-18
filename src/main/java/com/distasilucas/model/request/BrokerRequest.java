package com.distasilucas.model.request;

import com.distasilucas.entity.BrokerEntity;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record BrokerRequest(
        @NotEmpty
        @Size(min = 1, max = 32)
        String name
) {

    public BrokerEntity toNewEntity() {
        return new BrokerEntity(name);
    }

    public BrokerEntity toUpdatedEntity(UUID id) {
        return new BrokerEntity(id, name);
    }
}
