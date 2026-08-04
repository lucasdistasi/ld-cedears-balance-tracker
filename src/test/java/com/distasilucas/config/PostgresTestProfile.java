package com.distasilucas.config;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

/**
 * Test profile for integration tests that run against a real PostgreSQL container.
 * <p>
 * {@code quarkus.datasource.db-kind} is fixed at build time, so it cannot be
 * overridden by a {@code QuarkusTestResourceLifecycleManager} (which only
 * affects runtime config). Test profiles are augmentation inputs, which makes
 * this the only reliable way to switch the test datasource from H2 to
 * PostgreSQL for specific tests.
 */
public class PostgresTestProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of("quarkus.datasource.db-kind", "postgresql");
    }
}
