package com.distasilucas.service;

import com.distasilucas.model.event.CacheInvalidationEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Slf4j
@ApplicationScoped
public class CacheInvalidationEventPublisher {

    private final Event<CacheInvalidationEvent> eventPublisher;
    private final String applicationName;

    @Inject
    public CacheInvalidationEventPublisher(
            Event<CacheInvalidationEvent> eventPublisher,
            @ConfigProperty(name = "quarkus.application.name") String applicationName
    ) {
        this.eventPublisher = eventPublisher;
        this.applicationName = applicationName;
    }

    public void fire(String aggregateType, String aggregateId, String eventType) {
        var invalidationEvent = CacheInvalidationEvent.of(eventType, aggregateType, aggregateId, applicationName);
        log.info("Firing cache invalidation event: {}", invalidationEvent);
        eventPublisher.fire(invalidationEvent);
    }
}
