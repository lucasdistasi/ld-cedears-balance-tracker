package com.distasilucas.service;

import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.repository.DateBalanceRepository;
import com.distasilucas.resource.NoInfraProfile;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
@TestProfile(NoInfraProfile.class)
class DateBalanceServiceIT {

    @Inject
    DateBalanceService dateBalanceService;

    @Inject
    DateBalanceRepository dateBalanceRepository;

    @Inject
    Clock clock;

    private static final BigDecimal ARS_BALANCE = new BigDecimal("50000");
    private static final BigDecimal USD_BALANCE = new BigDecimal("40");

    @Test
    @TestTransaction
    void shouldSaveDateBalance() {
        var today = LocalDate.now(clock);

        dateBalanceService.upsert(ARS_BALANCE, USD_BALANCE);

        var found = dateBalanceRepository.find("date = ?1", today).firstResultOptional();

        assertTrue(found.isPresent());
        assertEquals(ARS_BALANCE, found.get().getBalance());
        assertEquals(USD_BALANCE, found.get().getUsdBalance());
        assertEquals(today, found.get().getDate());
    }

    @Test
    @TestTransaction
    void shouldUpdateDateBalance() {
        var today = LocalDate.now(clock);
        dateBalanceRepository.persist(new DateBalanceEntity(ARS_BALANCE, USD_BALANCE, today));
        var newArs = new BigDecimal("65450.15");
        var newUsd = new BigDecimal("45.45");

        dateBalanceService.upsert(newArs, newUsd);

        var found = dateBalanceRepository.find("date = ?1", today).firstResultOptional();

        assertTrue(found.isPresent());
        assertEquals(newArs, found.get().getBalance());
        assertEquals(newUsd, found.get().getUsdBalance());
        assertEquals(today, found.get().getDate());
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
}
