package com.distasilucas.service;

import com.distasilucas.AbstractRedisIntegrationTest;
import com.distasilucas.config.PostgresTestProfile;
import com.distasilucas.config.PostgresTestResource;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.repository.DateBalanceRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
@TestProfile(PostgresTestProfile.class)
@QuarkusTestResource(value = PostgresTestResource.class, restrictToAnnotatedClass = true)
class DateBalanceServiceIT extends AbstractRedisIntegrationTest {

    @Inject
    DateBalanceService dateBalanceService;

    @Inject
    DateBalanceRepository dateBalanceRepository;

    @Inject
    Clock clock;

    private static final BigDecimal ARS_BALANCE = new BigDecimal("50000");
    private static final BigDecimal USD_BALANCE = new BigDecimal("40");
    private static final int CONCURRENT_UPSERTS = 5;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(dateBalanceRepository::deleteAll);
    }

    @Test
    void shouldSaveDateBalance() {
        var today = LocalDate.now(clock);

        QuarkusTransaction.requiringNew().call(() -> {
            dateBalanceService.upsert(ARS_BALANCE, USD_BALANCE);

            var found = dateBalanceRepository.find("date = ?1", today).firstResultOptional();

            assertTrue(found.isPresent());
            assertEquals(0, ARS_BALANCE.compareTo(found.get().getBalance()));
            assertEquals(0, USD_BALANCE.compareTo(found.get().getUsdBalance()));
            assertEquals(today, found.get().getDate());
            return null;
        });
    }

    @Test
    void shouldUpdateDateBalance() {
        var today = LocalDate.now(clock);
        var newArs = new BigDecimal("65450.15");
        var newUsd = new BigDecimal("45.45");

        QuarkusTransaction.requiringNew().call(() -> {
            dateBalanceService.upsert(ARS_BALANCE, USD_BALANCE);
            dateBalanceService.upsert(newArs, newUsd);

            var found = dateBalanceRepository.find("date = ?1", today).firstResultOptional();

            assertTrue(found.isPresent());
            assertEquals(0, newArs.compareTo(found.get().getBalance()));
            assertEquals(0, newUsd.compareTo(found.get().getUsdBalance()));
            assertEquals(today, found.get().getDate());
            return null;
        });
    }

    @Test
    void shouldKeepSingleRowAndPreserveIdWhenUpsertingExistingDate() {
        var today = LocalDate.now(clock);
        var newArs = new BigDecimal("65450.15");
        var newUsd = new BigDecimal("45.45");

        var originalId = QuarkusTransaction.requiringNew().call(() -> {
            dateBalanceService.upsert(ARS_BALANCE, USD_BALANCE);

            return dateBalanceRepository.find("date = ?1", today).firstResult().getId();
        });

        QuarkusTransaction.requiringNew().call(() -> {
            dateBalanceService.upsert(newArs, newUsd);

            var rows = dateBalanceRepository.find("date = ?1", today).list();

            assertEquals(1, rows.size(), "ON CONFLICT must not create a duplicate row for the same date");
            var found = rows.getFirst();
            assertEquals(originalId, found.getId(), "ON CONFLICT DO UPDATE must keep the original row id");
            assertEquals(0, newArs.compareTo(found.getBalance()));
            assertEquals(0, newUsd.compareTo(found.getUsdBalance()));
            return null;
        });
    }

    @Test
    @Timeout(15)
    void shouldMergeConcurrentUpsertsForTheSameDate() {
        var today = LocalDate.now(clock);
        var balances = IntStream.rangeClosed(1, CONCURRENT_UPSERTS)
                .mapToObj(i -> new BigDecimal(i * 10000))
                .toList();
        var counter = new AtomicInteger();

        runWithConcurrency(CONCURRENT_UPSERTS, () -> {
            var balance = balances.get(counter.getAndIncrement());
            dateBalanceService.upsert(balance, balance);
            return null;
        });

        QuarkusTransaction.requiringNew().run(() -> {
            var rows = dateBalanceRepository.find("date = ?1", today).list();

            assertEquals(1, rows.size(),
                    "ON CONFLICT (date) DO UPDATE must serialize concurrent upserts into a single row");
            var found = rows.getFirst();
            var lastWriterWins = balances.stream()
                    .anyMatch(balance -> balance.compareTo(found.getBalance()) == 0);

            assertTrue(lastWriterWins,
                    "Last writer wins: balance must be exactly one of the written values, got " + found.getBalance());
        });
    }

    @Test
    @TestTransaction
    void shouldReturnDateBalanceWhenFindByDate() {
        var today = LocalDate.now(clock);
        var dateBalanceEntity = new DateBalanceEntity(ARS_BALANCE, USD_BALANCE, today);
        dateBalanceRepository.persist(dateBalanceEntity);

        var found = dateBalanceService.findByDate(today);

        assertTrue(found.isPresent());
        assertEquals(dateBalanceEntity.getBalance(), found.get().getBalance());
        assertEquals(dateBalanceEntity.getUsdBalance(), found.get().getUsdBalance());
        assertEquals(today, found.get().getDate());
    }

    @Test
    @TestTransaction
    void shouldReturnEmptyWhenFindByDate() {
        var today = LocalDate.now(clock);

        var found = dateBalanceService.findByDate(today.minusDays(10));

        assertTrue(found.isEmpty());
    }

    @Test
    @TestTransaction
    void shouldReturnDatesWhenFindByDates() {
        var today = LocalDate.now(clock);
        var yesterday = today.minusDays(1);
        var beforeYesterday = today.minusDays(2);
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1"), new BigDecimal("2"), beforeYesterday));
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("3"), new BigDecimal("4"), yesterday));
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("5"), new BigDecimal("6"), today));

        var found = dateBalanceService.findByDates(List.of(beforeYesterday, yesterday, today));

        assertEquals(3, found.size());
        assertEquals(List.of(beforeYesterday, yesterday, today), found.stream().map(DateBalanceEntity::getDate).toList());
    }

    @Test
    @TestTransaction
    void shouldReturnEmptyWhenFindByDates() {
        var today = LocalDate.now(clock);

        var found = dateBalanceService.findByDates(List.of(today.minusDays(10), today.minusDays(20)));

        assertTrue(found.isEmpty());
    }

    @Test
    @TestTransaction
    void shouldReturnDatesWhenFindBetweenDates() {
        var today = LocalDate.now(clock);
        var yesterday = today.minusDays(1);
        var beforeYesterday = today.minusDays(2);
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1"), new BigDecimal("2"), beforeYesterday));
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("3"), new BigDecimal("4"), yesterday));
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("5"), new BigDecimal("6"), today));

        var found = dateBalanceService.findBetweenDates(beforeYesterday, today);

        assertEquals(3, found.size());
        assertEquals(List.of(beforeYesterday, yesterday, today), found.stream().map(DateBalanceEntity::getDate).toList());
    }

    @Test
    @TestTransaction
    void shouldReturnEmptyWhenFindBetweenDates() {
        var today = LocalDate.now(clock);

        var found = dateBalanceService.findBetweenDates(today.minusDays(10), today.minusDays(5));

        assertTrue(found.isEmpty());
    }

    @Test
    @TestTransaction
    void shouldThrowApiExceptionWhenFindBetweenDates() {
        var today = LocalDate.now(clock);

        var ex = assertThrowsExactly(ApiException.class, () -> dateBalanceService.findBetweenDates(today, today.minusDays(1)));

        assertEquals("The 'from' date must be before the 'to' date", ex.getMessage());
        assertEquals(400, ex.getStatusCode());
        assertEquals("Bad Request", ex.getTitle());
        assertNull(ex.getDetail());
    }

    @Test
    @TestTransaction
    void shouldReturnEarliestDate() {
        var today = LocalDate.now(clock);
        var yesterday = today.minusDays(1);
        var twoDaysAgo = today.minusDays(2);
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1"), new BigDecimal("2"), twoDaysAgo));
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("3"), new BigDecimal("4"), yesterday));
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("5"), new BigDecimal("6"), today));

        var result = dateBalanceService.findEarliestDate();

        assertTrue(result.isPresent());
        assertEquals(twoDaysAgo, result.get());
    }

    @Test
    @TestTransaction
    void shouldReturnEmptyEarliestDateWhenNoData() {
        var result = dateBalanceService.findEarliestDate();

        assertTrue(result.isEmpty());
    }

    @Test
    @TestTransaction
    void shouldReturnLatestDate() {
        var today = LocalDate.now(clock);
        var yesterday = today.minusDays(1);
        var twoDaysAgo = today.minusDays(2);
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1"), new BigDecimal("2"), twoDaysAgo));
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("3"), new BigDecimal("4"), yesterday));
        dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("5"), new BigDecimal("6"), today));

        var result = dateBalanceService.findLatestDate();

        assertTrue(result.isPresent());
        assertEquals(today, result.get());
    }

    @Test
    @TestTransaction
    void shouldReturnEmptyLatestDateWhenNoData() {
        var result = dateBalanceService.findLatestDate();

        assertTrue(result.isEmpty());
    }

    private void runWithConcurrency(int parallelism, Callable<Void> task) {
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

            for (var future : futures) {
                future.get();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Test thread interrupted", exception);
        } catch (ExecutionException exception) {
            throw new AssertionError("Concurrent upsert failed unexpectedly", exception.getCause());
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
}
