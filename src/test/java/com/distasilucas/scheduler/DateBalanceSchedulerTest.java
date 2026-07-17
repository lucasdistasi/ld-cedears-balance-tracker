package com.distasilucas.scheduler;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.Price;
import com.distasilucas.service.CacheService;
import com.distasilucas.service.CedearService;
import com.distasilucas.service.DateBalanceService;
import com.distasilucas.service.InsightsService;
import com.distasilucas.service.TestUtils;
import com.distasilucas.service.external.CedearsServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DateBalanceSchedulerTest {

    @Mock
    private CedearService cedearService;

    @Mock
    private InsightsService insightsServiceMock;

    @Mock
    private DateBalanceService dateBalanceServiceMock;

    @Mock
    private CedearsServiceClient cedearsServiceClientMock;

    @Mock
    private CacheService cacheServiceMock;

    private DateBalanceScheduler dateBalanceScheduler;

    @BeforeEach
    void setUp() {
        dateBalanceScheduler = new DateBalanceScheduler(cedearService, insightsServiceMock, dateBalanceServiceMock, cedearsServiceClientMock, cacheServiceMock);
    }

    @Test
    void shouldUpsertDateBalance() {
        var broker = TestUtils.brokerEntity();
        var cedearApple = new CedearEntity(UUID.fromString("96c3b797-b942-4baf-86b1-de2ed942cc6d"), "AAPL", 2L, broker);
        var cedearTestla = new CedearEntity(UUID.fromString("7996ba9e-0da5-4a96-85dc-5af9d47ef25b"), "TSLA", 1L, broker);
        var cedearAAPL = new CedearClientResponse("AAPL", new Price("18160", "12.73"), null, 1L, "PPI", null);
        var cedearTSLA = new CedearClientResponse("TSLA", new Price("42180", "29.43"), null, 1L, "PPI", null);
        var cedears = List.of(cedearAAPL, cedearTSLA);
        var cedearsMap = cedears.stream().collect(Collectors.toMap(CedearClientResponse::ticker, cedear -> cedear));

        when(cedearService.findAll()).thenReturn(List.of(cedearApple, cedearTestla));
        when(cedearsServiceClientMock.findAllByTickers(List.of("AAPL", "TSLA"))).thenReturn(cedears);
        when(insightsServiceMock.calculateTotalBalances(List.of(cedearApple, cedearTestla), cedearsMap))
                .thenReturn(new AbstractMap.SimpleImmutableEntry<>(new BigDecimal("78500"), new BigDecimal("54.89")));

        dateBalanceScheduler.run();

        verify(dateBalanceServiceMock).upsert(new BigDecimal("78500"), new BigDecimal("54.89"));
    }

    @Test
    void shouldNotUpsertWhenNoCedearsFound() {
        when(cedearService.findAll()).thenReturn(Collections.emptyList());

        dateBalanceScheduler.run();

        verify(dateBalanceServiceMock, never()).upsert(any(), any());
    }
}
