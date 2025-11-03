package com.distasilucas.scheduler;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.Cedear;
import com.distasilucas.model.external.Price;
import com.distasilucas.service.CedearService;
import com.distasilucas.service.DateBalanceService;
import com.distasilucas.service.TestUtils;
import com.distasilucas.service.external.CedearsServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DateBalanceSchedulerTest {

    @Mock
    private CedearService cedearService;

    @Mock
    private CedearsServiceClient cedearsServiceClient;

    @Mock
    private DateBalanceService dateBalanceService;

    private DateBalanceScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new DateBalanceScheduler(cedearService, cedearsServiceClient, dateBalanceService);
    }

    @Test
    void shouldUpsertDateBalance() {
        var broker = TestUtils.brokerEntity();
        var cedearApple = new CedearEntity(UUID.fromString("96c3b797-b942-4baf-86b1-de2ed942cc6d"), "AAPL", 2L, broker);
        var cedearTestla = new CedearEntity(UUID.fromString("7996ba9e-0da5-4a96-85dc-5af9d47ef25b"), "TSLA", 1L, broker);
        var cedearAAPL = new Cedear("AAPL", new Price("18160", "12.73"), null, 1L, "PPI", null);
        var cedearTSLA = new Cedear("TSLA", new Price("42180", "29.43"), null, 1L, "PPI", null);

        when(cedearService.findAll()).thenReturn(List.of(cedearApple, cedearTestla));
        when(cedearsServiceClient.findAllByTickers(List.of("AAPL", "TSLA"))).thenReturn(List.of(cedearAAPL, cedearTSLA));

        scheduler.run();

        var expectedArs = new BigDecimal("78500").setScale(2, RoundingMode.HALF_EVEN);
        var expectedUsd = new BigDecimal("54.89").setScale(2, RoundingMode.HALF_EVEN);

        verify(dateBalanceService).upsert(expectedArs, expectedUsd);
    }

    @Test
    void shouldNotUpsertWhenNoCedearsFound() {
        when(cedearService.findAll()).thenReturn(Collections.emptyList());

        scheduler.run();

        verify(dateBalanceService, never()).upsert(any(), any());
    }
}
