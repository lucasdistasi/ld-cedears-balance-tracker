package com.distasilucas.resource;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

public class NoInfraProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
                "quarkus.kafka.devservices.enabled", "false",
                "mp.messaging.outgoing.transactions-out.enabled", "false",
                "quarkus.log.category.\"org.apache.kafka\".level", "OFF",
                "quarkus.log.category.\"io.smallrye.reactive.messaging\".level", "OFF",
                "quarkus.log.category.\"io.smallrye.reactive.messaging.kafka\".level", "OFF",
                "quarkus.log.category.\"io.quarkus.kafka.client.deployment.DevServicesKafkaProcessor\".level", "OFF"
        );
    }
}


