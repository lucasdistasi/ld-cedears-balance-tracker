package com.distasilucas.service;

import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.model.event.CacheInvalidationTrigger;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import com.distasilucas.repository.DateBalanceRepository;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import jakarta.enterprise.event.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DateBalanceServiceTest {

    @Mock
    private DateBalanceRepository dateBalanceRepositoryMock;

    @Mock
    private PanacheQuery<DateBalanceEntity> panacheQueryMock;

    @Mock
    private Event<CacheInvalidationTriggerEvent> cacheInvalidationEventMock;

    private DateBalanceService dateBalanceService;
    private Clock fixedClock;

    @BeforeEach
    void setUp() {
        var zone = ZoneId.of("UTC");
        var fixedInstant = Instant.parse("2025-10-01T00:00:00Z");
        fixedClock = Clock.fixed(fixedInstant, zone);
        dateBalanceService = new DateBalanceService(fixedClock, dateBalanceRepositoryMock, cacheInvalidationEventMock);
    }

    @Test
    void shouldUpsertDateBalance() {
        var arsBalance = new BigDecimal("1234.5678");
        var usdBalance = new BigDecimal("987.6543");
        var today = LocalDate.now(fixedClock);
        var dateBalanceEntityCaptor = ArgumentCaptor.forClass(DateBalanceEntity.class);

        doNothing().when(dateBalanceRepositoryMock).saveOrUpdate(dateBalanceEntityCaptor.capture());

        dateBalanceService.upsert(arsBalance, usdBalance);
        var savedEntity = dateBalanceEntityCaptor.getValue();

        assertNotNull(savedEntity);
        assertEquals(arsBalance, savedEntity.getBalance());
        assertEquals(usdBalance, savedEntity.getUsdBalance());
        assertEquals(today, savedEntity.getDate());
        verify(dateBalanceRepositoryMock).saveOrUpdate(savedEntity);

        var cacheInvalidationEventCaptor = ArgumentCaptor.forClass(CacheInvalidationTriggerEvent.class);
        verify(cacheInvalidationEventMock).fire(cacheInvalidationEventCaptor.capture());

        var event = cacheInvalidationEventCaptor.getValue();
        assertEquals(CacheInvalidationTrigger.DATE_BALANCE_UPDATED, event.trigger());
        assertNull(event.brokerId());
        assertNull(null, event.ticker());
    }

    @Test
    void shouldFindDateBalancesByDates() {
        var dates = List.of(
                LocalDate.of(2025, Month.OCTOBER, 1),
                LocalDate.of(2025, Month.OCTOBER, 2),
                LocalDate.of(2025, Month.OCTOBER, 3)
        );
        var entities = List.of(TestUtils.dateBalanceEntity());

        when(dateBalanceRepositoryMock.findByDates(dates)).thenReturn(entities);

        var result = dateBalanceService.findByDates(dates);

        assertEquals(entities, result);
        verify(dateBalanceRepositoryMock).findByDates(dates);
    }

    @Test
    void shouldFindDateBalanceByDateWhenExists() {
        var date = LocalDate.of(2025, Month.OCTOBER, 1);
        var entity = TestUtils.dateBalanceEntity();

        when(dateBalanceRepositoryMock.find("date = ?1", date)).thenReturn(panacheQueryMock);
        when(panacheQueryMock.firstResultOptional()).thenReturn(Optional.of(entity));

        var result = dateBalanceService.findByDate(date);

        assertTrue(result.isPresent());
        assertEquals(entity, result.get());
        verify(dateBalanceRepositoryMock).find("date = ?1", date);
        verify(panacheQueryMock).firstResultOptional();
    }

    @Test
    void shouldReturnEmptyWhenFindByDateDoesNotExist() {
        var date = LocalDate.of(2025, Month.OCTOBER, 2);

        when(dateBalanceRepositoryMock.find("date = ?1", date)).thenReturn(panacheQueryMock);
        when(panacheQueryMock.firstResultOptional()).thenReturn(Optional.empty());

        var result = dateBalanceService.findByDate(date);

        assertTrue(result.isEmpty());
        verify(dateBalanceRepositoryMock).find("date = ?1", date);
        verify(panacheQueryMock).firstResultOptional();
    }

    @Test
    void shouldFindDateBalanceBetweenDates() {
        var from = LocalDate.of(2025, Month.OCTOBER, 1);
        var to = LocalDate.of(2025, Month.OCTOBER, 3);
        var entities = List.of(TestUtils.dateBalanceEntity());

        when(dateBalanceRepositoryMock.findBetweenDates(from, to)).thenReturn(entities);

        var result = dateBalanceService.findBetweenDates(from, to);

        assertEquals(entities, result);
        verify(dateBalanceRepositoryMock).findBetweenDates(from, to);
    }

    @Test
    void shouldFindEarliestDateWhenExists() {
        var date = LocalDate.of(2025, Month.JANUARY, 1);

        when(dateBalanceRepositoryMock.findEarliestDate()).thenReturn(Optional.of(date));

        var result = dateBalanceService.findEarliestDate();

        assertTrue(result.isPresent());
        assertEquals(date, result.get());
        verify(dateBalanceRepositoryMock).findEarliestDate();
    }

    @Test
    void shouldReturnEmptyWhenNoEarliestDateExists() {
        when(dateBalanceRepositoryMock.findEarliestDate()).thenReturn(Optional.empty());

        var result = dateBalanceService.findEarliestDate();

        assertTrue(result.isEmpty());
        verify(dateBalanceRepositoryMock).findEarliestDate();
    }

    @Test
    void shouldFindLatestDateWhenExists() {
        var date = LocalDate.of(2025, Month.OCTOBER, 1);

        when(dateBalanceRepositoryMock.findLatestDate()).thenReturn(Optional.of(date));

        var result = dateBalanceService.findLatestDate();

        assertTrue(result.isPresent());
        assertEquals(date, result.get());
        verify(dateBalanceRepositoryMock).findLatestDate();
    }

    @Test
    void shouldReturnEmptyWhenNoLatestDateExists() {
        when(dateBalanceRepositoryMock.findLatestDate()).thenReturn(Optional.empty());

        var result = dateBalanceService.findLatestDate();

        assertTrue(result.isEmpty());
        verify(dateBalanceRepositoryMock).findLatestDate();
    }
}
