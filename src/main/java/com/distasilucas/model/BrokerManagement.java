package com.distasilucas.model;

public record BrokerManagement(
        Broker broker,
        boolean canEdit,
        boolean canDelete
) {
}
