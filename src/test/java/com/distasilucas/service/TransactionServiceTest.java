package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.TransactionEvent;
import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.service.external.CedearsServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static com.distasilucas.model.TransactionType.BUY;
import static com.distasilucas.model.TransactionType.SELL;
import static com.distasilucas.service.TestUtils.BROKER_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private CedearService cedearServiceMock;

    @Mock
    private BrokerService brokerServiceMock;

    @Mock
    private CacheService cacheServiceMock;

    @Mock
    private CedearsServiceClient cedearsServiceClientMock;

    @Mock
    private OutboxPublisherService outboxPublisherServiceMock;

    private static final String TRANSACTION_TOPIC = "save-cedear-transaction-topic";

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(
                cedearServiceMock,
                brokerServiceMock,
                cacheServiceMock,
                cedearsServiceClientMock,
                outboxPublisherServiceMock,
                TRANSACTION_TOPIC
        );
    }

    @Test
    void shouldThrowApiExceptionWhenSellingCedearWithoutHoldings() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                1L,
                SELL,
                new BigDecimal("50000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.empty());

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(transactionRequest));

        assertEquals("No holdings for 'SPY' were found", exception.getMessage());
        assertEquals(404, exception.getStatusCode());
        verify(cedearServiceMock, never()).updateQuantity(any());
        verify(cedearServiceMock, never()).deleteById(any());
    }

    @Test
    void shouldThrowApiExceptionWhenSellingCedearWithInsufficientBalance() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                21L,
                SELL,
                new BigDecimal("50000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );
        var cedearEntity = TestUtils.cedearEntity();

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.of(cedearEntity));

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(transactionRequest));

        assertEquals("Not enough balance", exception.getMessage());
        verify(cedearServiceMock, never()).updateQuantity(any());
        verify(cedearServiceMock, never()).deleteById(any());
    }

    @Test
    void shouldDeleteCedearWhenSellingAllQuantity() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                20L,
                SELL,
                new BigDecimal("50000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );
        var cedearEntity = TestUtils.cedearEntity();

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.of(cedearEntity));

        transactionService.execute(transactionRequest);

        verify(cedearServiceMock).deleteById(cedearEntity.getId());
        verify(cedearServiceMock, never()).updateQuantity(any());
        verifyOutboxEventPublished(transactionRequest);
    }

    @Test
    void shouldUpdateQuantityWhenSellingPartialQuantity() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                10L,
                SELL,
                new BigDecimal("50000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );
        var brokerEntity = TestUtils.brokerEntity();
        var cedearEntity = TestUtils.cedearEntity();
        var captor = ArgumentCaptor.forClass(CedearEntity.class);

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(brokerEntity);
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.of(cedearEntity));

        transactionService.execute(transactionRequest);

        verify(cedearServiceMock).updateQuantity(captor.capture());
        verify(cedearServiceMock, never()).deleteById(any());

        var updatedCedear = captor.getValue();
        assertEquals(UUID.fromString("1733baaf-f676-48b1-b7a0-5f6597e1ba7e"), updatedCedear.getId());
        assertEquals("SPY", updatedCedear.getTicker());
        assertEquals(10L, updatedCedear.getQuantity());
        assertEquals(brokerEntity.getId(), updatedCedear.getBroker().getId());
        verifyOutboxEventPublished(transactionRequest);
    }

    @Test
    void shouldUpdateQuantityWhenBuyingExistingCedear() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );
        var brokerEntity = TestUtils.brokerEntity();
        var existingCedearEntity = TestUtils.cedearEntity();
        var captor = ArgumentCaptor.forClass(CedearEntity.class);

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(brokerEntity);
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.of(existingCedearEntity));
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());

        transactionService.execute(transactionRequest);

        verify(cedearServiceMock).updateQuantity(captor.capture());
        verify(cedearServiceMock, never()).save(any());

        var updatedCedear = captor.getValue();
        assertEquals(UUID.fromString("1733baaf-f676-48b1-b7a0-5f6597e1ba7e"), updatedCedear.getId());
        assertEquals("SPY", updatedCedear.getTicker());
        assertEquals(25L, updatedCedear.getQuantity());
        assertEquals(brokerEntity.getId(), updatedCedear.getBroker().getId());
        verifyOutboxEventPublished(transactionRequest);
    }

    @Test
    void shouldSaveNewCedearWhenBuyingNonExistingCedear() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );
        var brokerEntity = TestUtils.brokerEntity();
        var captor = ArgumentCaptor.forClass(CedearEntity.class);

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(brokerEntity);
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.empty());
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());

        transactionService.execute(transactionRequest);

        verify(cedearServiceMock).save(captor.capture());
        verify(cedearServiceMock, never()).updateQuantity(any());

        var savedCedear = captor.getValue();
        assertEquals("SPY", savedCedear.getTicker());
        assertEquals(5L, savedCedear.getQuantity());
        assertEquals(brokerEntity.getId(), savedCedear.getBroker().getId());
        verifyOutboxEventPublished(transactionRequest);
    }

    private void verifyOutboxEventPublished(TransactionRequest request) {
        var expectedAggregateId = request.ticker() + "_" + BROKER_ID;
        var eventCaptor = ArgumentCaptor.forClass(TransactionEvent.class);

        verify(outboxPublisherServiceMock).publishOutboxEvent(eq(expectedAggregateId), eq(TRANSACTION_TOPIC), eventCaptor.capture());

        var event = eventCaptor.getValue();
        var expectedUnitPrice = request.subtotal().divide(BigDecimal.valueOf(request.quantity()), 6, RoundingMode.HALF_UP);

        assertNotNull(event.idempotencyKey());
        assertEquals(request.ticker(), event.ticker());
        assertEquals(request.quantity(), event.quantity());
        assertEquals(request.type(), event.transactionType());
        assertEquals(expectedUnitPrice, event.unitPrice());
        assertEquals(BigDecimal.ONE, event.ccl());
        assertEquals(request.taxes(), event.taxes());
        assertEquals("Balanz", event.broker());
        assertEquals(request.date(), event.date());
    }
}
