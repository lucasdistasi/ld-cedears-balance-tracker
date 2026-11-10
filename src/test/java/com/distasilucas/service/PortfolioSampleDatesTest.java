package com.distasilucas.service;

import com.distasilucas.mapper.PortfolioInsightsMapper;
import com.distasilucas.service.external.CedearsServiceClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PortfolioSampleDatesTest {

    @Mock
    private CedearService cedearServiceMock;

    @Mock
    private CedearsServiceClient cedearsClientMock;

    @Mock
    private DateBalanceService dateBalanceServiceMock;

    @Mock
    private BrokerService brokerServiceMock;

    private final Clock clock = Clock.fixed(Instant.parse("2026-04-25T12:00:00Z"), ZoneOffset.UTC);

    private PortfolioInsightsService portfolioInsightsService;

    @BeforeEach
    void setUp() {
        portfolioInsightsService = new PortfolioInsightsService(
                clock,
                cedearServiceMock,
                brokerServiceMock,
                dateBalanceServiceMock,
                cedearsClientMock,
                new PortfolioInsightsMapper()
        );
    }

    @Test
    void shouldGenerateSampleDatesIncludingBothEnds() {
        var from = LocalDate.of(2026, Month.APRIL, 1);
        var to = LocalDate.of(2026, Month.APRIL, 7);

        var dates = portfolioInsightsService.generateSampleDates(from, to, 3);

        assertEquals(from, dates.getFirst());
        assertEquals(to, dates.getLast());
        verifyNoInteractions(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock, brokerServiceMock);
    }

    @Test
    void shouldGenerateCorrectNumberOfDistinctDates() {
        var from = LocalDate.of(2026, Month.JANUARY, 1);
        var to = LocalDate.of(2026, Month.DECEMBER, 31);

        var dates = portfolioInsightsService.generateSampleDates(from, to, 12);

        assertEquals(12, dates.size());
        verifyNoInteractions(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock, brokerServiceMock);
    }

    @Test
    void shouldReturnSingleDateWhenPointsIsOne() {
        var from = LocalDate.of(2026, Month.APRIL, 1);
        var to = LocalDate.of(2026, Month.APRIL, 30);

        var dates = portfolioInsightsService.generateSampleDates(from, to, 1);

        assertEquals(1, dates.size());
        assertEquals(from, dates.getFirst());
        verifyNoInteractions(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock, brokerServiceMock);
    }

    @Test
    void shouldNotContainDuplicatesInGeneratedSampleDates() {
        // Very short range: 1 day, 7 points → many offsets collapse to same date
        var from = LocalDate.of(2026, Month.APRIL, 1);
        var to = LocalDate.of(2026, Month.APRIL, 2);

        var dates = portfolioInsightsService.generateSampleDates(from, to, 7);

        assertEquals(dates.size(), (int) dates.stream().distinct().count());
        verifyNoInteractions(cedearServiceMock, cedearsClientMock, dateBalanceServiceMock, brokerServiceMock);
    }
}
