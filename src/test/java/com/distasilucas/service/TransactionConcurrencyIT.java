package com.distasilucas.service;

import com.distasilucas.config.PostgresTestProfile;
import com.distasilucas.config.PostgresTestResource;
import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.TransactionType;
import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.repository.BrokerRepository;
import com.distasilucas.repository.CedearRepository;
import com.distasilucas.service.external.CedearsServiceClient;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestProfile(PostgresTestProfile.class)
@QuarkusTestResource(value = PostgresTestResource.class, restrictToAnnotatedClass = true)
class TransactionConcurrencyIT {

    private static final UUID BROKER_ID = UUID.randomUUID();
    private static final int CONCURRENT_TRANSACTIONS = 2;

    @Inject
    TransactionService transactionService;

    @Inject
    BrokerRepository brokerRepository;

    @Inject
    CedearRepository cedearRepository;

    @InjectMock
    CedearsServiceClient cedearsServiceClient;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            cedearRepository.deleteAll();
            brokerRepository.deleteAll();
            var broker = new BrokerEntity(BROKER_ID, "Test Broker");
            brokerRepository.persist(broker);
            cedearRepository.persist(new CedearEntity("SPY", 1L, broker));
        });

        when(cedearsServiceClient.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(cedearsServiceClient.findByTicker("AAPL")).thenReturn(TestUtils.aaplCedear());
        when(cedearsServiceClient.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(new BigDecimal("1450.00"));
    }

    @Test
    @Timeout(15)
    void shouldAllowOnlyOneConcurrentSellOfTheLastUnit() {
        var request = transactionRequest("SPY", TransactionType.SELL);

        var outcomes = runConcurrently(() -> execute(request));

        assertEquals(1, count(outcomes, Outcome.SUCCESS));
        assertEquals(1, count(outcomes, Outcome.API_EXCEPTION));
        QuarkusTransaction.requiringNew().run(() ->
                assertEquals(0, cedearRepository.count("ticker = ?1 and broker.id = ?2", "SPY", BROKER_ID))
        );
    }

    @Test
    @Timeout(15)
    void shouldMergeConcurrentFirstTimeBuys() {
        var request = transactionRequest("AAPL", TransactionType.BUY);

        var outcomes = runConcurrently(() -> execute(request));

        assertEquals(CONCURRENT_TRANSACTIONS, count(outcomes, Outcome.SUCCESS));
        QuarkusTransaction.requiringNew().run(() -> {
            var cedears = cedearRepository.find("ticker = ?1 and broker.id = ?2", "AAPL", BROKER_ID).list();

            assertEquals(1, cedears.size());
            assertEquals(2L, cedears.getFirst().getQuantity());
        });
    }

    private List<Outcome> runConcurrently(Callable<Outcome> task) {
        var ready = new CountDownLatch(CONCURRENT_TRANSACTIONS);
        var start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(CONCURRENT_TRANSACTIONS)) {
            var futures = IntStream.range(0, CONCURRENT_TRANSACTIONS)
                    .mapToObj(_ -> executor.submit(() -> {
                        ready.countDown();
                        await(start);
                        return task.call();
                    }))
                    .toList();

            ready.await();
            start.countDown();

            return futures.stream()
                    .map(this::getResult)
                    .toList();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Test thread interrupted", exception);
        }
    }

    private Outcome execute(TransactionRequest request) {
        try {
            transactionService.execute(request);
            return Outcome.SUCCESS;
        } catch (ApiException _) {
            return Outcome.API_EXCEPTION;
        }
    }

    private TransactionRequest transactionRequest(String ticker, TransactionType type) {
        return new TransactionRequest(
                ticker,
                1L,
                type,
                BigDecimal.TEN,
                null,
                BROKER_ID,
                LocalDateTime.now()
        );
    }

    private long count(List<Outcome> outcomes, Outcome expected) {
        return outcomes.stream()
                .filter(outcome -> outcome == expected)
                .count();
    }

    private Outcome getResult(Future<Outcome> future) {
        try {
            return future.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Test thread interrupted", exception);
        } catch (ExecutionException exception) {
            throw new AssertionError("Concurrent transaction failed unexpectedly", exception.getCause());
        }
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Test thread interrupted", exception);
        }
    }

    private enum Outcome {
        SUCCESS,
        API_EXCEPTION
    }
}
