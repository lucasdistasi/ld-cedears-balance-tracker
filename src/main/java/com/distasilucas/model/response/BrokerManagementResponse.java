package com.distasilucas.model.response;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Broker response with the operations currently allowed for management")
public record BrokerManagementResponse(
        UUID id,
        String name,

        @Schema(description = "False when the broker has at least one associated CEDEAR", examples = "true")
        boolean canEdit,

        @Schema(description = "False when the broker has at least one associated CEDEAR", examples = "true")
        boolean canDelete
) {
}
