package com.distasilucas.config;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Clock;
import java.time.ZoneId;

@Singleton
public class AppConfig {

    @ConfigProperty(name = "app.timezone", defaultValue = "UTC")
    String clockZone;

    @Produces
    @Singleton
    public Clock clock() {
        return Clock.system(ZoneId.of(clockZone));
    }
}