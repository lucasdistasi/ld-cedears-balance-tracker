package com.distasilucas.config;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Map;

public class PostgresTestResource implements QuarkusTestResourceLifecycleManager {

    private PostgreSQLContainer container;

    @Override
    public Map<String, String> start() {
        container = new PostgreSQLContainer(System.getProperty("postgres.test.image", "postgres:18-alpine"))
                .withDatabaseName("cedears_balance_test")
                .withUsername("test")
                .withPassword("test");
        container.start();

        // NOTE: db-kind is not set here because it is fixed at build time.
        // It is overridden by PostgresTestProfile.
        return Map.of(
                "quarkus.datasource.jdbc.url", container.getJdbcUrl(),
                "quarkus.datasource.username", container.getUsername(),
                "quarkus.datasource.password", container.getPassword(),
                "quarkus.hibernate-orm.schema-management.strategy", "drop-and-create",
                "quarkus.flyway.enabled", "false",
                "quarkus.scheduler.enabled", "false"
        );
    }

    @Override
    public void stop() {
        if (container != null) {
            container.stop();
        }
    }
}
