package com.distasilucas.config;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import io.micrometer.core.instrument.config.MeterFilter;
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

    @Produces
    @Singleton
    public MeterFilter applicationTag() {
        return new MeterFilter() {
            @Override
            public Meter.Id map(Meter.Id id) {
                return id.withTag(Tag.of("application", "ld-cedears-balance-tracker"));
            }
        };
    }

    @Produces
    @Singleton
    public MeterFilter percentileHistogramConfig() {
        return new MeterFilter() {
            @Override
            public DistributionStatisticConfig configure(Meter.Id id, DistributionStatisticConfig config) {
                if (id.getName().startsWith("http.server.requests")) {
                    return DistributionStatisticConfig.builder()
                            .percentilesHistogram(true)
                            .build()
                            .merge(config);
                }
                return config;
            }
        };
    }
}