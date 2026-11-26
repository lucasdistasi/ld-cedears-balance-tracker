package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.TransactionEvent;
import com.distasilucas.model.event.CacheInvalidationTrigger;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.repository.CedearTransactionIdempotencyRepository;
import com.distasilucas.service.external.ArsDollarServiceClient;
import com.distasilucas.service.external.CedearsServiceClient;
import jakarta.enterprise.event.Event;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static com.distasilucas.model.TransactionType.BUY;
import static com.distasilucas.model.TransactionType.SELL;
import static com.distasilucas.service.TestUtils.BROKER_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final BigDecimal CCL_VALUE = new BigDecimal("1450.00");

    @Mock
    private CedearService cedearServiceMock;

    @Mock
    private BrokerService brokerServiceMock;

    @Mock
    private CedearTransactionIdempotencyRepository idempotencyRepositoryMock;

    @Mock
    private CedearsServiceClient cedearsServiceClientMock;

    @Mock
    private ArsDollarServiceClient arsDollarServiceClientMock;

    @Mock
    private OutboxPublisherService outboxPublisherServiceMock;

    @Mock
    private Event<CacheInvalidationTriggerEvent> cacheInvalidationEventMock;

    private static final String TRANSACTION_TOPIC = "save-cedear-transaction-topic";
    private static final String IDEMPOTENCY_KEY = "service-test-key";

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(
                cedearServiceMock,
                brokerServiceMock,
                idempotencyRepositoryMock,
                cedearsServiceClientMock,
                arsDollarServiceClientMock,
                outboxPublisherServiceMock,
                cacheInvalidationEventMock,
                TRANSACTION_TOPIC
        );
        lenient().when(idempotencyRepositoryMock.insertIfAbsent(anyString(), anyString())).thenReturn(1);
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
        var emptyEntity = new CedearEntity(
                cedearEntity.getId(),
                cedearEntity.getTicker(),
                0L,
                cedearEntity.getBroker()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);
        when(cedearServiceMock.subtractQuantityIfEnough("SPY", 20L, BROKER_ID)).thenReturn(1);
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID))
                .thenReturn(Optional.of(emptyEntity));

        transactionService.execute(IDEMPOTENCY_KEY, transactionRequest);

        verify(cedearServiceMock).deleteById(cedearEntity.getId());
        verifyOutboxEventPublished(transactionRequest, CCL_VALUE);
        verifyCedearCacheEventFired("SPY", CacheInvalidationTrigger.CEDEAR_SOLD);
    }

    @Test
    void shouldNotDeleteCedearWhenSellingPartially() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                10L,
                SELL,
                new BigDecimal("50000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );
        var remainingEntity = new CedearEntity(
                TestUtils.CEDEAR_ID,
                "SPY",
                10L,
                TestUtils.brokerEntity()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);
        when(cedearServiceMock.subtractQuantityIfEnough("SPY", 10L, BROKER_ID)).thenReturn(1);
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID))
                .thenReturn(Optional.of(remainingEntity));

        transactionService.execute(IDEMPOTENCY_KEY, transactionRequest);

        verify(cedearServiceMock).subtractQuantityIfEnough("SPY", 10L, BROKER_ID);
        verify(cedearServiceMock, never()).deleteById(any());
        verifyOutboxEventPublished(transactionRequest, CCL_VALUE);
        verifyCedearCacheEventFired("SPY", CacheInvalidationTrigger.CEDEAR_SOLD);
    }

    @Test
    void shouldAtomicallyAddQuantityWhenBuying() {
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

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(brokerEntity);
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);

        transactionService.execute(IDEMPOTENCY_KEY, transactionRequest);

        verify(cedearServiceMock).addQuantity("SPY", 5L, BROKER_ID);
        verifyOutboxEventPublished(transactionRequest, CCL_VALUE);
        verifyCedearCacheEventFired("SPY", CacheInvalidationTrigger.CEDEAR_BOUGHT);
    }

    @Test
    void shouldValidateTickerOnSellByCallingCedearsServiceClient() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                20L,
                SELL,
                new BigDecimal("50000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );
        var emptyEntity = new CedearEntity(
                TestUtils.CEDEAR_ID,
                "SPY",
                0L,
                TestUtils.brokerEntity()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearServiceMock.subtractQuantityIfEnough("SPY", 20L, BROKER_ID)).thenReturn(1);
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.of(emptyEntity));

        transactionService.execute(IDEMPOTENCY_KEY, transactionRequest);

        verify(cedearsServiceClientMock).findByTicker("SPY");
        verify(arsDollarServiceClientMock).findCclMidPriceByDate(any(LocalDate.class));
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
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);
        when(cedearServiceMock.subtractQuantityIfEnough("SPY", 1L, BROKER_ID)).thenReturn(0);
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.empty());

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));

        assertEquals("No holdings for 'SPY' were found", exception.getMessage());
        assertEquals(404, exception.getStatusCode());
        verify(cedearServiceMock, never()).deleteById(any());
        verify(cedearServiceMock, never()).addQuantity(anyString(), anyLong(), any(UUID.class));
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
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);
        when(cedearServiceMock.subtractQuantityIfEnough("SPY", 21L, BROKER_ID)).thenReturn(0);
        when(cedearServiceMock.findByTickerAndBrokerId("SPY", BROKER_ID)).thenReturn(Optional.of(cedearEntity));

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));

        assertEquals("Not enough balance", exception.getMessage());
        assertEquals(400, exception.getStatusCode());
        verify(cedearServiceMock, never()).deleteById(any());
        verify(cedearServiceMock, never()).addQuantity(anyString(), anyLong(), any(UUID.class));
    }

    @Test
    void shouldThrowApiExceptionWhenCclIsNull() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(null);

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));

        assertEquals(502, exception.getStatusCode());
        assertNotNull(exception.getMessage());
        verify(outboxPublisherServiceMock, never()).publishOutboxEvent(anyString(), anyString(), any(TransactionEvent.class));
    }

    @Test
    void shouldThrowApiExceptionWhenCclIsZero() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(BigDecimal.ZERO);

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));

        assertEquals(502, exception.getStatusCode());
        verify(outboxPublisherServiceMock, never()).publishOutboxEvent(anyString(), anyString(), any(TransactionEvent.class));
    }

    @Test
    void shouldThrowApiExceptionWhenCclIsNegative() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(new BigDecimal("-1"));

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));

        assertEquals(502, exception.getStatusCode());
        verify(outboxPublisherServiceMock, never()).publishOutboxEvent(anyString(), anyString(), any(TransactionEvent.class));
    }

    @Test
    void shouldPropagateExceptionFromCedearServiceClientFindByTicker() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("SPY")).thenThrow(new ApiException("Cedear not found", Response.Status.NOT_FOUND));
        lenient().when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);

        assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));
        verify(outboxPublisherServiceMock, never()).publishOutboxEvent(anyString(), anyString(), any(TransactionEvent.class));
    }

    @Test
    void shouldWrapNonRuntimeFailureFromCedearServiceClientInApiException() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("SPY")).thenThrow(new AssertionError("unexpected linkage failure"));

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("Failed to resolve transaction data", exception.getMessage());
        verify(outboxPublisherServiceMock, never()).publishOutboxEvent(anyString(), anyString(), any(TransactionEvent.class));
    }

    @Test
    void shouldPropagateExceptionFromCclServiceClientFindCclMidPriceByDate() {
        var transactionRequest = new TransactionRequest(
                "SPY",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        lenient().when(cedearsServiceClientMock.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class)))
                .thenThrow(new ApiException("CCL upstream failed", Response.Status.BAD_GATEWAY));

        assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));
        verify(outboxPublisherServiceMock, never()).publishOutboxEvent(anyString(), anyString(), any(TransactionEvent.class));
    }

    @Test
    void shouldFailWithoutAnyDbMutationWhenBuyingNonExistentTicker() {
        var transactionRequest = new TransactionRequest(
                "INVALID",
                5L,
                BUY,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("INVALID")).thenReturn(null);
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        assertEquals("Cedear 'INVALID' not found", exception.getMessage());
        verify(cedearServiceMock, never()).addQuantity(anyString(), anyLong(), any(UUID.class));
        verify(cedearServiceMock, never()).deleteById(any());
        verify(cedearServiceMock, never()).findByTickerAndBrokerId(anyString(), any(UUID.class));
        verify(outboxPublisherServiceMock, never()).publishOutboxEvent(anyString(), anyString(), any(TransactionEvent.class));
    }

    @Test
    void shouldFailWithoutAnyDbMutationWhenSellingNonExistentTicker() {
        var transactionRequest = new TransactionRequest(
                "INVALID",
                5L,
                SELL,
                new BigDecimal("25000"),
                Collections.emptyMap(),
                BROKER_ID,
                LocalDateTime.now()
        );

        when(brokerServiceMock.findById(BROKER_ID)).thenReturn(TestUtils.brokerEntity());
        when(cedearsServiceClientMock.findByTicker("INVALID")).thenReturn(null);
        when(arsDollarServiceClientMock.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(CCL_VALUE);

        var exception = assertThrows(ApiException.class, () -> transactionService.execute(IDEMPOTENCY_KEY, transactionRequest));

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        assertEquals("Cedear 'INVALID' not found", exception.getMessage());
        verify(cedearServiceMock, never()).addQuantity(anyString(), anyLong(), any(UUID.class));
        verify(cedearServiceMock, never()).deleteById(any());
        verify(cedearServiceMock, never()).findByTickerAndBrokerId(anyString(), any(UUID.class));
        verify(outboxPublisherServiceMock, never()).publishOutboxEvent(anyString(), anyString(), any(TransactionEvent.class));
    }

    private void verifyOutboxEventPublished(TransactionRequest request, BigDecimal expectedCcl) {
        var expectedAggregateId = request.ticker() + "_" + BROKER_ID;
        var eventCaptor = ArgumentCaptor.forClass(TransactionEvent.class);

        verify(outboxPublisherServiceMock).publishOutboxEvent(eq(expectedAggregateId), eq(TRANSACTION_TOPIC), eventCaptor.capture());

        var event = eventCaptor.getValue();
        var expectedUnitPrice = request.subtotal().divide(BigDecimal.valueOf(request.quantity()), 6, RoundingMode.HALF_UP);

        assertEquals(IDEMPOTENCY_KEY, event.idempotencyKey());
        assertEquals(request.ticker(), event.ticker());
        assertEquals(request.quantity(), event.quantity());
        assertEquals(request.type(), event.transactionType());
        assertEquals(expectedUnitPrice, event.unitPrice());
        assertEquals(expectedCcl, event.ccl());
        assertEquals(request.taxes(), event.taxes());
        assertEquals("Balanz", event.broker());
        assertEquals(request.date(), event.date());
    }

    private void verifyCedearCacheEventFired(String expectedTicker, CacheInvalidationTrigger expectedTrigger) {
        var eventCaptor = ArgumentCaptor.forClass(CacheInvalidationTriggerEvent.class);
        verify(cacheInvalidationEventMock).fire(eventCaptor.capture());

        var captured = eventCaptor.getValue();
        assertEquals(expectedTrigger, captured.trigger());
        assertEquals(expectedTicker, captured.ticker());
        assertNull(captured.brokerId());
    }
}
