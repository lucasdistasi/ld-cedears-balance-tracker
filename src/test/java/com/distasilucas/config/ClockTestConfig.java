package com.distasilucas.config;

import io.quarkus.arc.profile.IfBuildProfile;
import jakarta.annotation.Priority;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Singleton;
import jakarta.ws.rs.Produces;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

@Alternative
@Priority(1)
@IfBuildProfile("test")
public class ClockTestConfig {

    @Produces
    @Singleton
    public Clock clock() {
        return Clock.fixed(Instant.parse("2026-03-15T10:20:00Z"), ZoneId.of("UTC"));
    }
}
