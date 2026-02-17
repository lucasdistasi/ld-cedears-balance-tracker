package com.distasilucas.service;

import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.repository.DateBalanceRepository;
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
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DateBalanceServiceTest {

    @Mock
    private DateBalanceRepository dateBalanceRepositoryMock;

    private DateBalanceService dateBalanceService;
    private Clock fixedClock;

    @BeforeEach
    void setUp() {
        var zone = ZoneId.of("UTC");
        var fixedInstant = Instant.parse("2025-10-01T00:00:00Z");
        fixedClock = Clock.fixed(fixedInstant, zone);
        dateBalanceService = new DateBalanceService(dateBalanceRepositoryMock, fixedClock);
    }

    @Test
    void shouldUpsert() {
        var arsBalance = new BigDecimal("1234.5678");
        var usdBalance = new BigDecimal("987.6543");
        var today = LocalDate.now(fixedClock);
        var captor = ArgumentCaptor.forClass(DateBalanceEntity.class);

        doNothing().when(dateBalanceRepositoryMock).saveOrUpdate(captor.capture());

        dateBalanceService.upsert(arsBalance, usdBalance);
        var savedEntity = captor.getValue();

        assertNotNull(savedEntity);
        assertEquals(arsBalance, savedEntity.getBalance());
        assertEquals(usdBalance, savedEntity.getUsdBalance());
        assertEquals(today, savedEntity.getDate());
    }

    @Test
    void shouldFindByDates() {
        var dates = List.of(
                LocalDate.of(2025, 10, 1),
                LocalDate.of(2025, 10, 2),
                LocalDate.of(2025, 10, 3)
        );
        var entities = List.of(TestUtils.dateBalanceEntity());

        when(dateBalanceRepositoryMock.findByDates(dates)).thenReturn(entities);

        var result = dateBalanceService.findByDates(dates);

        assertEquals(entities, result);
        verify(dateBalanceRepositoryMock).findByDates(dates);
    }

    @Test
    void shouldFindBetweenDates() {
        var from = LocalDate.of(2025, 10, 1);
        var to = LocalDate.of(2025, 10, 3);
        var entities = List.of(TestUtils.dateBalanceEntity());

        when(dateBalanceRepositoryMock.findBetweenDates(from, to)).thenReturn(entities);

        var result = dateBalanceService.findBetweenDates(from, to);

        assertEquals(entities, result);
        verify(dateBalanceRepositoryMock).findBetweenDates(from, to);
    }
}
