package com.distasilucas.model.event;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record CacheInvalidationEvent(
        String eventType,
        String aggregateType,
        String aggregateId,
        String source,
        UUID eventId,
        Instant occurredAt
) {

    @JsonCreator
    public CacheInvalidationEvent(
            @JsonProperty("eventType") String eventType,
            @JsonProperty("aggregateType") String aggregateType,
            @JsonProperty("aggregateId") String aggregateId,
            @JsonProperty("source") String source,
            @JsonProperty("eventId") UUID eventId,
            @JsonProperty("occurredAt") Instant occurredAt
    ) {
        this.eventType = eventType;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.source = source;
        this.eventId = eventId == null ? UUID.randomUUID() : eventId;
        this.occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }

    public static CacheInvalidationEvent of(String eventType, String aggregateType, String aggregateId, String source) {
        return new CacheInvalidationEvent(
                eventType,
                aggregateType,
                aggregateId,
                source,
                UUID.randomUUID(),
                Instant.now()
        );
    }
}