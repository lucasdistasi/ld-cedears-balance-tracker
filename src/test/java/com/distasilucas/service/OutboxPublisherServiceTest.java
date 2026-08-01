package com.distasilucas.service;

import com.distasilucas.entity.OutboxEntity;
import com.distasilucas.model.TransactionEvent;
import com.distasilucas.model.TransactionType;
import com.distasilucas.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherServiceTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private OutboxPublisherService outboxPublisherService;

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-07-31T10:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        outboxPublisherService = new OutboxPublisherService(FIXED_CLOCK, new ObjectMapper(), outboxEventRepository);
    }

    @Test
    void shouldPersistOutboxEventWithBuyTransactionType() throws Exception {
        var objectMapper = new ObjectMapper();

        var transactionEvent = new TransactionEvent(
                "idemp-1",
                "AAPL",
                10L,
                TransactionType.BUY,
                new BigDecimal("150.00"),
                new BigDecimal("140.00"),
                Map.of("tax", new BigDecimal("1.25")),
                "Balanz",
                null
        );
        var expectedPayload = """
                {
                  "idempotencyKey": "idemp-1",
                  "ticker": "AAPL",
                  "quantity": 10,
                  "transactionType": "BUY",
                  "unitPrice": 150.00,
                  "ccl": 140.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "broker": "Balanz",
                  "date": null
                }
                """;

        outboxPublisherService.publishOutboxEvent("AAPL", "save-cedear-transaction-topic", transactionEvent);

        var captor = ArgumentCaptor.forClass(OutboxEntity.class);
        verify(outboxEventRepository).persist(captor.capture());

        var entity = captor.getValue();
        assertEquals("AAPL", entity.getAggregateId());
        assertEquals("save-cedear-transaction-topic", entity.getTopic());
        assertEquals("BuyTransactionCreated", entity.getType());
        assertEquals(objectMapper.readTree(expectedPayload), objectMapper.readTree(entity.getPayload()));
        assertNotNull(entity.getId());
        assertNotNull(entity.getCreatedAt());
    }

    @Test
    void shouldPersistOutboxEventWithSellTransactionType() throws Exception {
        var objectMapper = new ObjectMapper();

        var transactionEvent = new TransactionEvent(
                "idemp-2",
                "TSLA",
                5L,
                TransactionType.SELL,
                new BigDecimal("250.00"),
                new BigDecimal("240.00"),
                Map.of(),
                "Balanz",
                null
        );
        var expectedPayload = """
                {
                  "idempotencyKey": "idemp-2",
                  "ticker": "TSLA",
                  "quantity": 5,
                  "transactionType": "SELL",
                  "unitPrice": 250.00,
                  "ccl": 240.00,
                  "taxes": {},
                  "broker": "Balanz",
                  "date": null
                }
                """;

        outboxPublisherService.publishOutboxEvent("TSLA", "save-cedear-transaction-topic", transactionEvent);

        var captor = ArgumentCaptor.forClass(OutboxEntity.class);
        verify(outboxEventRepository).persist(captor.capture());

        assertEquals("SellTransactionCreated", captor.getValue().getType());
        assertEquals(objectMapper.readTree(expectedPayload), objectMapper.readTree(captor.getValue().getPayload()));
    }

    @Test
    void shouldThrowRuntimeExceptionWhenSerializationFails() throws Exception {
        var objectMapper = mock(ObjectMapper.class);
        outboxPublisherService = new OutboxPublisherService(FIXED_CLOCK, objectMapper, outboxEventRepository);

        var transactionEvent = new TransactionEvent(
                "idemp-3",
                "AAPL",
                10L,
                TransactionType.BUY,
                new BigDecimal("150.00"),
                null,
                null,
                "Balanz",
                null
        );

        when(objectMapper.writeValueAsString(transactionEvent)).thenThrow(new RuntimeException("JSON error"));

        assertThrows(RuntimeException.class, () ->
                outboxPublisherService.publishOutboxEvent("AAPL", "topic", transactionEvent));

        verify(outboxEventRepository, never()).persist(any(OutboxEntity.class));
    }
}
