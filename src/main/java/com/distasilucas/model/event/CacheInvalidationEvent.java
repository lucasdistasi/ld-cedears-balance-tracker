package com.distasilucas.model.event;

import java.time.Instant;
import java.util.UUID;

public record CacheInvalidationEvent(
        String eventType,
        String source,
        UUID eventId,
        Instant occurredAt
) {

    public static CacheInvalidationEvent of(String eventType, String source) {
        return new CacheInvalidationEvent(eventType, source, UUID.randomUUID(), Instant.now());
    }
}
