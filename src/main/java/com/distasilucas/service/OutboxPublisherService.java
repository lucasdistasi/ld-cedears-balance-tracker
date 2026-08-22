package com.distasilucas.service;

import com.distasilucas.entity.OutboxEntity;
import com.distasilucas.model.TransactionEvent;
import com.distasilucas.model.TransactionType;
import com.distasilucas.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class OutboxPublisherService {

    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxEventRepository;

    @Transactional(Transactional.TxType.MANDATORY)
    public void publishOutboxEvent(String aggregateId, String topicName, TransactionEvent transactionEvent) {
        log.debug("Publishing outbox event in topic {}", topicName);

        try {
            String payloadJson = objectMapper.writeValueAsString(transactionEvent);
            String eventType = transactionEvent.transactionType() == TransactionType.BUY
                    ? "BuyTransactionCreated"
                    : "SellTransactionCreated";
            OutboxEntity outboxEvent = new OutboxEntity(topicName, aggregateId, eventType, payloadJson, LocalDateTime.now(clock));

            outboxEventRepository.persist(outboxEvent);
            log.debug("Persisted outbox event: {}", outboxEvent);
        } catch (Exception e) {
            log.error("Failed to serialize or save OutboxEvent", e);
            throw new RuntimeException("Could not publish outbox event", e);
        }
    }
}
