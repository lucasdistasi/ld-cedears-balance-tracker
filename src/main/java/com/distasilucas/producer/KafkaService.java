package com.distasilucas.producer;

import com.distasilucas.model.TransactionEvent;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

@Slf4j
@ApplicationScoped
public class KafkaService {

    @Channel("transactions-out")
    Emitter<TransactionEvent> emitter;

    @ConfigProperty(name = "mp.messaging.outgoing.transactions-out.topic")
    String topicName;

    public void sendEvent(TransactionEvent event) {
        log.info("Sending Kafka TransactionEvent {} to topic {}", event, topicName);

        emitter.send(event)
                .whenComplete((result, failure) -> {
                    if (failure == null) {
                        log.info("Message sent to Kafka: {}", event);
                    } else {
                        log.error("Error sending Kafka: {}", event, failure);
                    }
                });
    }
}
