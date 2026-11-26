package com.distasilucas.service;

import com.distasilucas.AbstractRedisIntegrationTest;
import com.distasilucas.config.PostgresTestProfile;
import com.distasilucas.config.PostgresTestResource;
import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.TransactionType;
import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.repository.BrokerRepository;
import com.distasilucas.repository.CedearRepository;
import com.distasilucas.repository.CedearTransactionIdempotencyRepository;
import com.distasilucas.repository.OutboxEventRepository;
import com.distasilucas.service.external.ArsDollarServiceClient;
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
class TransactionConcurrencyIT extends AbstractRedisIntegrationTest {

    private static final UUID BROKER_ID = UUID.randomUUID();
    private static final int CONCURRENT_TRANSACTIONS = 2;
    private static final int PARTIAL_SELL_RACE_TRANSACTIONS = 5;
    private static final String IDEMPOTENCY_KEY = UUID.randomUUID().toString();

    @Inject
    TransactionService transactionService;

    @Inject
    BrokerRepository brokerRepository;

    @Inject
    CedearRepository cedearRepository;

    @Inject
    CedearTransactionIdempotencyRepository idempotencyRepository;

    @Inject
    OutboxEventRepository outboxEventRepository;

    @InjectMock
    CedearsServiceClient cedearsServiceClient;

    @InjectMock
    ArsDollarServiceClient arsDollarServiceClient;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            cedearRepository.deleteAll();
            brokerRepository.deleteAll();
            idempotencyRepository.deleteAll();
            var broker = new BrokerEntity(BROKER_ID, "Test Broker");
            brokerRepository.persist(broker);
            cedearRepository.persist(new CedearEntity("SPY", 1L, broker));
        });

        when(cedearsServiceClient.findByTicker("SPY")).thenReturn(TestUtils.cedear());
        when(cedearsServiceClient.findByTicker("AAPL")).thenReturn(TestUtils.aaplCedear());
        when(arsDollarServiceClient.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(new BigDecimal("1450.00"));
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
    void shouldNotProduceNegativeQuantityOnPartialSellRace() {
        QuarkusTransaction.requiringNew().run(() -> {
            cedearRepository.deleteAll();
            var broker = brokerRepository.findById(BROKER_ID);
            cedearRepository.persist(new CedearEntity("SPY", 10L, broker));
        });

        var raceRequest = new TransactionRequest(
                "SPY",
                3L,
                TransactionType.SELL,
                BigDecimal.TEN,
                null,
                BROKER_ID,
                LocalDateTime.now()
        );

        var outcomes = runWithConcurrency(PARTIAL_SELL_RACE_TRANSACTIONS, () -> execute(raceRequest));

        QuarkusTransaction.requiringNew().run(() -> {
            var cedears = cedearRepository.find("ticker = ?1 and broker.id = ?2", "SPY", BROKER_ID).list();

            assertEquals(1, cedears.size(), "Row should remain because there is still 1 unit left");
            assertEquals(1L, cedears.getFirst().getQuantity(),
                    "Final quantity must never go below the requested amount and must reflect exactly the successful subtractions");
        });

        var successes = count(outcomes, Outcome.SUCCESS);
        var failures = count(outcomes, Outcome.API_EXCEPTION);

        assertEquals(PARTIAL_SELL_RACE_TRANSACTIONS, outcomes.size(), "All transactions must complete");
        assertEquals(3, successes, "With initial quantity=10 and 5 sales of 3 units, exactly 3 should succeed (10 -> 7 -> 4 -> 1)");
        assertEquals(PARTIAL_SELL_RACE_TRANSACTIONS - 3, failures, "The remaining 2 attempts must fail with 'Not enough balance'");
    }

    @Test
    @Timeout(15)
    void shouldAdvanceVersionOnEveryNativeMutation() {
        QuarkusTransaction.requiringNew().run(() -> {
            cedearRepository.deleteAll();
            var broker = brokerRepository.findById(BROKER_ID);
            cedearRepository.persist(new CedearEntity("SPY", 5L, broker));
        });
        var initialVersion = QuarkusTransaction.requiringNew().call(() -> {
            var row = cedearRepository.find("ticker = ?1 and broker.id = ?2", "SPY", BROKER_ID).firstResult();

            return row.getVersion();
        });
        var transactionRequest = transactionRequest("SPY", TransactionType.BUY);

        execute(transactionRequest);

        var versionAfterBuy = QuarkusTransaction.requiringNew().call(() -> {
            var row = cedearRepository.find("ticker = ?1 and broker.id = ?2", "SPY", BROKER_ID).firstResult();

            return row.getVersion();
        });

        assertEquals(initialVersion + 1L, versionAfterBuy,
                "BUY on an existing row (native UPSERT DO UPDATE branch) must bump version by 1");

        var sellRequest = new TransactionRequest(
                "SPY",
                2L,
                TransactionType.SELL,
                BigDecimal.TEN,
                null,
                BROKER_ID,
                LocalDateTime.now()
        );

        execute(sellRequest);

        var versionAfterSell = QuarkusTransaction.requiringNew().call(() -> {
            var row = cedearRepository.find("ticker = ?1 and broker.id = ?2", "SPY", BROKER_ID).firstResult();

            return row.getVersion();
        });

        assertEquals(versionAfterBuy + 1L, versionAfterSell,
                "SELL (native UPDATE in subtractQuantityIfEnough) must bump version by 1");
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

    @Test
    @Timeout(15)
    void shouldApplyConcurrentRetriesWithTheSameIdempotencyKeyOnlyOnce() {
        var request = transactionRequest("AAPL", TransactionType.BUY);
        var initialOutboxCount = QuarkusTransaction.requiringNew().call(outboxEventRepository::count);

        var outcomes = runWithConcurrency(5, () -> execute(IDEMPOTENCY_KEY, request));

        assertEquals(5, count(outcomes, Outcome.SUCCESS));
        QuarkusTransaction.requiringNew().run(() -> {
            var holdings = cedearRepository.find("ticker = ?1 and broker.id = ?2", "AAPL", BROKER_ID).list();

            assertEquals(1, holdings.size());
            assertEquals(1L, holdings.getFirst().getQuantity());
            assertEquals(initialOutboxCount + 1, outboxEventRepository.count());
        });
    }

    private List<Outcome> runConcurrently(Callable<Outcome> task) {
        return runWithConcurrency(CONCURRENT_TRANSACTIONS, task);
    }

    private List<Outcome> runWithConcurrency(int parallelism, Callable<Outcome> task) {
        var ready = new CountDownLatch(parallelism);
        var start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(parallelism)) {
            var futures = IntStream.range(0, parallelism)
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

    private Outcome execute(String idempotencyKey, TransactionRequest request) {
        try {
            transactionService.execute(idempotencyKey, request);
            return Outcome.SUCCESS;
        } catch (ApiException _) {
            return Outcome.API_EXCEPTION;
        }
    }

    private Outcome execute(TransactionRequest request) {
        return execute(UUID.randomUUID().toString(), request);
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
