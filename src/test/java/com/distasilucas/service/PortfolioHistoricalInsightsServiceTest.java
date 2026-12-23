package com.distasilucas.service;

import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.mapper.PortfolioInsightsMapper;
import com.distasilucas.model.DateRange;
import com.distasilucas.service.external.CedearsServiceClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioHistoricalInsightsServiceTest {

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
    @DisplayName("ONE_WEEK: should return empty when no records found for historical balances")
    void shouldReturnEmptyWhenNoRecordsFoundForHistoricalBalances() {
        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 19),
                LocalDate.of(2026, Month.APRIL, 20),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 23),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(Collections.emptyList());

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isEmpty());
        verifyFindByDates(DateRange.ONE_WEEK);
    }

    @Test
    @DisplayName("ONE_WEEK: should return empty when only one record found for historical balances")
    void shouldReturnEmptyWhenOnlyOneRecordFoundForHistoricalBalances() {
        var singleRecord = List.of(
                new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000"), new BigDecimal("10"), LocalDate.of(2026, Month.APRIL, 18))
        );

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 19),
                LocalDate.of(2026, Month.APRIL, 20),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 23),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(singleRecord);

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isEmpty());
        verifyFindByDates(DateRange.ONE_WEEK);
    }

    @Test
    @DisplayName("ONE_WEEK: should return historical balances when multiple records found")
    void shouldReturnHistoricalBalancesWhenMultipleRecordsFound() {
        // ONE_WEEK: days=7, targetPoints=7
        // clock is fixed at 2026-04-25, so from = 2026-04-18
        // sample dates (totalDays=7, points=7): 04-18, 04-19, 04-20, 04-22, 04-23, 04-24, 04-25
        // DB returns 3 records sorted ASC: 18th, 22nd, 25th
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 18));
        var middle = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1050.00"), new BigDecimal("10.50"), LocalDate.of(2026, Month.APRIL, 22));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1200.00"), new BigDecimal("12.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 19),
                LocalDate.of(2026, Month.APRIL, 20),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 23),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, middle, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isPresent());
        var balances = result.get();

        // entries sorted ASC (oldest first)
        assertEquals(3, balances.balances().size());
        assertEquals("2026-04-18", balances.balances().getFirst().date());
        assertEquals("2026-04-22", balances.balances().get(1).date());
        assertEquals("2026-04-25", balances.balances().get(2).date());

        assertEquals(new BigDecimal("1200.00"), balances.balances().get(2).balance().ars());
        assertEquals(new BigDecimal("12.00"), balances.balances().get(2).balance().usd());

        // arsChange = (1200 - 1000) / 1000 * 100 = 20.00
        assertEquals(20.0, balances.change().arsChange());
        // usdChange = (12 - 10) / 10 * 100 = 20.00
        assertEquals(20.0, balances.change().usdChange());

        // arsDifference = 1200 - 1000 = 200.00
        assertEquals(new BigDecimal("200.00"), balances.priceDifference().arsDifference());
        // usdDifference = 12 - 10 = 2.00
        assertEquals(new BigDecimal("2.00"), balances.priceDifference().usdDifference());
        verifyFindByDates(DateRange.ONE_WEEK);
    }

    @Test
    @DisplayName("LAST_DAY: should return historical balances when both ends are found")
    void shouldReturnHistoricalBalancesForLastDay() {
        // LAST_DAY: days=1, targetPoints=2 → sample dates: [04-24, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 24));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1100.00"), new BigDecimal("11.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.LAST_DAY);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2026-04-24", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        assertEquals(new BigDecimal("1100.00"), balances.balances().get(1).balance().ars());
        assertEquals(new BigDecimal("11.00"), balances.balances().get(1).balance().usd());
        // arsChange = (1100 - 1000) / 1000 * 100 = 10.00
        assertEquals(10.0, balances.change().arsChange());
        assertEquals(10.0, balances.change().usdChange());
        assertEquals(new BigDecimal("100.00"), balances.priceDifference().arsDifference());
        assertEquals(new BigDecimal("1.00"), balances.priceDifference().usdDifference());
        verifyFindByDates(DateRange.LAST_DAY);
    }

    @Test
    @DisplayName("THREE_DAYS: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForThreeDays() {
        // THREE_DAYS: days=3, targetPoints=3 → sample dates: [04-22, 04-24, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("900.00"), new BigDecimal("9.00"), LocalDate.of(2026, Month.APRIL, 22));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1080.00"), new BigDecimal("10.80"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.THREE_DAYS);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2026-04-22", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (1080 - 900) / 900 * 100 = 20.00
        assertEquals(20.0, balances.change().arsChange());
        assertEquals(20.0, balances.change().usdChange());
        assertEquals(new BigDecimal("180.00"), balances.priceDifference().arsDifference());
        assertEquals(new BigDecimal("1.80"), balances.priceDifference().usdDifference());
        verifyFindByDates(DateRange.THREE_DAYS);
    }

    @Test
    @DisplayName("ONE_MONTH: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForOneMonth() {
        // ONE_MONTH: days=30, targetPoints=10
        // sample dates: [03-26, 03-29, 04-02, 04-05, 04-08, 04-12, 04-15, 04-18, 04-22, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("800.00"), new BigDecimal("8.00"), LocalDate.of(2026, Month.MARCH, 26));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.MARCH, 26),
                LocalDate.of(2026, Month.MARCH, 29),
                LocalDate.of(2026, Month.APRIL, 2),
                LocalDate.of(2026, Month.APRIL, 5),
                LocalDate.of(2026, Month.APRIL, 8),
                LocalDate.of(2026, Month.APRIL, 12),
                LocalDate.of(2026, Month.APRIL, 15),
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_MONTH);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2026-03-26", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (1000 - 800) / 800 * 100 = 25.00
        assertEquals(25.0, balances.change().arsChange());
        assertEquals(25.0, balances.change().usdChange());
        assertEquals(new BigDecimal("200.00"), balances.priceDifference().arsDifference());
        assertEquals(new BigDecimal("2.00"), balances.priceDifference().usdDifference());
        verifyFindByDates(DateRange.ONE_MONTH);
    }

    @Test
    @DisplayName("THREE_MONTHS: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForThreeMonths() {
        // THREE_MONTHS: days=90, targetPoints=12
        // sample dates: [01-25, 02-02, 02-10, 02-19, 02-27, 03-07, 03-15, 03-23, 03-31, 04-09, 04-17, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("500.00"), new BigDecimal("5.00"), LocalDate.of(2026, Month.JANUARY, 25));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.JANUARY, 25),
                LocalDate.of(2026, Month.FEBRUARY, 2),
                LocalDate.of(2026, Month.FEBRUARY, 10),
                LocalDate.of(2026, Month.FEBRUARY, 19),
                LocalDate.of(2026, Month.FEBRUARY, 27),
                LocalDate.of(2026, Month.MARCH, 7),
                LocalDate.of(2026, Month.MARCH, 15),
                LocalDate.of(2026, Month.MARCH, 23),
                LocalDate.of(2026, Month.MARCH, 31),
                LocalDate.of(2026, Month.APRIL, 9),
                LocalDate.of(2026, Month.APRIL, 17),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.THREE_MONTHS);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2026-01-25", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (1000 - 500) / 500 * 100 = 100.00
        assertEquals(100.0, balances.change().arsChange());
        assertEquals(100.0, balances.change().usdChange());
        assertEquals(new BigDecimal("500.00"), balances.priceDifference().arsDifference());
        assertEquals(new BigDecimal("5.00"), balances.priceDifference().usdDifference());
        verifyFindByDates(DateRange.THREE_MONTHS);
    }

    @Test
    @DisplayName("SIX_MONTHS: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForSixMonths() {
        // SIX_MONTHS: days=180, targetPoints=15
        // sample dates: [2025-10-27, 11-09, 11-22, 12-05, 12-17, 12-30, 2026-01-12, 01-25, 02-07, 02-20, 03-05, 03-17, 03-30, 04-12, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("400.00"), new BigDecimal("4.00"), LocalDate.of(2025, Month.OCTOBER, 27));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("600.00"), new BigDecimal("6.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2025, Month.OCTOBER, 27),
                LocalDate.of(2025, Month.NOVEMBER, 9),
                LocalDate.of(2025, Month.NOVEMBER, 22),
                LocalDate.of(2025, Month.DECEMBER, 5),
                LocalDate.of(2025, Month.DECEMBER, 17),
                LocalDate.of(2025, Month.DECEMBER, 30),
                LocalDate.of(2026, Month.JANUARY, 12),
                LocalDate.of(2026, Month.JANUARY, 25),
                LocalDate.of(2026, Month.FEBRUARY, 7),
                LocalDate.of(2026, Month.FEBRUARY, 20),
                LocalDate.of(2026, Month.MARCH, 5),
                LocalDate.of(2026, Month.MARCH, 17),
                LocalDate.of(2026, Month.MARCH, 30),
                LocalDate.of(2026, Month.APRIL, 12),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.SIX_MONTHS);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2025-10-27", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (600 - 400) / 400 * 100 = 50.00
        assertEquals(50.0, balances.change().arsChange());
        assertEquals(50.0, balances.change().usdChange());
        assertEquals(new BigDecimal("200.00"), balances.priceDifference().arsDifference());
        assertEquals(new BigDecimal("2.00"), balances.priceDifference().usdDifference());
        verifyFindByDates(DateRange.SIX_MONTHS);
    }

    @Test
    @DisplayName("ONE_YEAR: should return historical balances when records are found")
    void shouldReturnHistoricalBalancesForOneYear() {
        // ONE_YEAR: days=365, targetPoints=20
        // sample dates: [2025-04-25, 05-14, 06-02, 06-22, 07-11, 07-30, 08-18, 09-06, 09-26, 10-15, 11-03, 11-22, 12-12, 12-31, 2026-01-19, 02-07, 02-26, 03-18, 04-06, 04-25]
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("200.00"), new BigDecimal("2.00"), LocalDate.of(2025, Month.APRIL, 25));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2025, Month.APRIL, 25),
                LocalDate.of(2025, Month.MAY, 14),
                LocalDate.of(2025, Month.JUNE, 2),
                LocalDate.of(2025, Month.JUNE, 22),
                LocalDate.of(2025, Month.JULY, 11),
                LocalDate.of(2025, Month.JULY, 30),
                LocalDate.of(2025, Month.AUGUST, 18),
                LocalDate.of(2025, Month.SEPTEMBER, 6),
                LocalDate.of(2025, Month.SEPTEMBER, 26),
                LocalDate.of(2025, Month.OCTOBER, 15),
                LocalDate.of(2025, Month.NOVEMBER, 3),
                LocalDate.of(2025, Month.NOVEMBER, 22),
                LocalDate.of(2025, Month.DECEMBER, 12),
                LocalDate.of(2025, Month.DECEMBER, 31),
                LocalDate.of(2026, Month.JANUARY, 19),
                LocalDate.of(2026, Month.FEBRUARY, 7),
                LocalDate.of(2026, Month.FEBRUARY, 26),
                LocalDate.of(2026, Month.MARCH, 18),
                LocalDate.of(2026, Month.APRIL, 6),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_YEAR);

        assertTrue(result.isPresent());
        var balances = result.get();

        assertEquals(2, balances.balances().size());
        assertEquals("2025-04-25", balances.balances().getFirst().date());
        assertEquals("2026-04-25", balances.balances().get(1).date());
        // arsChange = (1000 - 200) / 200 * 100 = 400.00
        assertEquals(400.0, balances.change().arsChange());
        assertEquals(400.0, balances.change().usdChange());
        assertEquals(new BigDecimal("800.00"), balances.priceDifference().arsDifference());
        assertEquals(new BigDecimal("8.00"), balances.priceDifference().usdDifference());
        verifyFindByDates(DateRange.ONE_YEAR);
    }

    @Test
    @DisplayName("ONE_WEEK: should return 100% change when oldest balance is zero in historical balances")
    void shouldReturnHundredPercentChangeWhenOldestBalanceIsZeroInHistoricalBalances() {
        var oldest = new DateBalanceEntity(UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, LocalDate.of(2026, Month.APRIL, 18));
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("500.00"), new BigDecimal("5.00"), LocalDate.of(2026, Month.APRIL, 25));

        when(dateBalanceServiceMock.findByDates(List.of(
                LocalDate.of(2026, Month.APRIL, 18),
                LocalDate.of(2026, Month.APRIL, 19),
                LocalDate.of(2026, Month.APRIL, 20),
                LocalDate.of(2026, Month.APRIL, 22),
                LocalDate.of(2026, Month.APRIL, 23),
                LocalDate.of(2026, Month.APRIL, 24),
                LocalDate.of(2026, Month.APRIL, 25)
        ))).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isPresent());
        assertEquals(100.0, result.get().change().arsChange());
        assertEquals(100.0, result.get().change().usdChange());
        verifyFindByDates(DateRange.ONE_WEEK);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = DateRange.class, names = "ALL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Should return empty optional when no records are found for historical balances")
    void shouldReturnEmptyWhenNoRecordsForAllDateRanges(DateRange dateRange) {
        var today = LocalDate.now(clock);
        var from = today.minusDays(dateRange.days);
        var sampleDates = portfolioInsightsService.generateSampleDates(from, today, dateRange.targetPoints);

        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(Collections.emptyList());

        var result = portfolioInsightsService.retrieveHistoricalBalances(dateRange);

        assertTrue(result.isEmpty());
        verify(dateBalanceServiceMock).findByDates(sampleDates);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = DateRange.class, names = "ALL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Should return empty optional when only one record is found for historical balances")
    void shouldReturnEmptyWhenOneRecordForAllDateRanges(DateRange dateRange) {
        var today = LocalDate.now(clock);
        var from = today.minusDays(dateRange.days);
        var sampleDates = portfolioInsightsService.generateSampleDates(from, today, dateRange.targetPoints);
        var singleRecord = List.of(
                new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000"), new BigDecimal("10"), from)
        );

        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(singleRecord);

        var result = portfolioInsightsService.retrieveHistoricalBalances(dateRange);

        assertTrue(result.isEmpty());
        verify(dateBalanceServiceMock).findByDates(sampleDates);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = DateRange.class, names = "ALL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Should return historical balances with correct change calculations for all date ranges")
    void shouldReturnHistoricalBalancesWithCorrectCalculationsForAllDateRanges(DateRange dateRange) {
        // oldest: ars=1000.00, usd=10.00 | newest: ars=1200.00, usd=12.00
        // arsChange = (1200 - 1000) / 1000 * 100 = 20.00
        // usdChange = (12 - 10) / 10 * 100 = 20.00
        // arsDiff = 200.00 | usdDiff = 2.00
        var today = LocalDate.now(clock);
        var from = today.minusDays(dateRange.days);
        var sampleDates = portfolioInsightsService.generateSampleDates(from, today, dateRange.targetPoints);
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), from);
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1200.00"), new BigDecimal("12.00"), today);

        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(dateRange);

        assertTrue(result.isPresent());
        var balances = result.get();

        // ASC order: oldest first
        assertEquals(today.toString(), balances.balances().get(1).date());
        assertEquals(from.toString(), balances.balances().getFirst().date());
        assertEquals(new BigDecimal("1200.00"), balances.balances().get(1).balance().ars());
        assertEquals(new BigDecimal("12.00"), balances.balances().get(1).balance().usd());

        assertEquals(20.0, balances.change().arsChange());
        assertEquals(20.0, balances.change().usdChange());
        assertEquals(new BigDecimal("200.00"), balances.priceDifference().arsDifference());
        assertEquals(new BigDecimal("2.00"), balances.priceDifference().usdDifference());
        verify(dateBalanceServiceMock).findByDates(sampleDates);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = DateRange.class, names = "ALL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Should return 100% change when oldest balance is zero for all date ranges")
    void shouldReturnHundredPercentChangeWhenOldestIsZeroForAllDateRanges(DateRange dateRange) {
        var today = LocalDate.now(clock);
        var from = today.minusDays(dateRange.days);
        var sampleDates = portfolioInsightsService.generateSampleDates(from, today, dateRange.targetPoints);
        var oldest = new DateBalanceEntity(UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, from);
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("500.00"), new BigDecimal("5.00"), today);

        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(dateRange);

        assertTrue(result.isPresent());
        assertEquals(100.0, result.get().change().arsChange());
        assertEquals(100.0, result.get().change().usdChange());
        verify(dateBalanceServiceMock).findByDates(sampleDates);
    }

    @Test
    @DisplayName("Should return zero change when both oldest and newest balances are zero")
    void shouldReturnZeroChangeWhenBothOldestAndNewestBalancesAreZero() {
        var today = LocalDate.now(clock);
        var from = today.minusDays(DateRange.ONE_WEEK.days);
        var oldest = new DateBalanceEntity(UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, from);
        var newest = new DateBalanceEntity(UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, today);

        when(dateBalanceServiceMock.findByDates(portfolioInsightsService.generateSampleDates(from, today, DateRange.ONE_WEEK.targetPoints)))
                .thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ONE_WEEK);

        assertTrue(result.isPresent());
        assertEquals(0.0, result.get().change().arsChange());
        assertEquals(0.0, result.get().change().usdChange());
        verifyFindByDates(DateRange.ONE_WEEK);
    }

    @Test
    @DisplayName("ALL: should return empty when no data exists in DB")
    void shouldReturnEmptyForAllRangeWhenNoData() {
        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.empty());

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isEmpty());
        verify(dateBalanceServiceMock).findEarliestDate();
    }

    @Test
    @DisplayName("ALL: should return empty when no latest date exists")
    void shouldReturnEmptyForAllRangeWhenLatestDateIsMissing() {
        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.of(LocalDate.of(2026, Month.APRIL, 1)));
        when(dateBalanceServiceMock.findLatestDate()).thenReturn(Optional.empty());

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isEmpty());
        verify(dateBalanceServiceMock).findEarliestDate();
        verify(dateBalanceServiceMock).findLatestDate();
    }

    @Test
    @DisplayName("ALL: should return empty when earliest equals latest (single stored date)")
    void shouldReturnEmptyForAllRangeWhenEarliestEqualsLatest() {
        var today = LocalDate.now(clock);

        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.of(today));
        when(dateBalanceServiceMock.findLatestDate()).thenReturn(Optional.of(today));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isEmpty());
        verify(dateBalanceServiceMock).findEarliestDate();
        verify(dateBalanceServiceMock).findLatestDate();
    }

    @Test
    @DisplayName("ALL: should return empty when findByDates returns fewer than 2 records")
    void shouldReturnEmptyForAllRangeWhenFewerThanTwoRecords() {
        // from = 2026-03-06 (today - 50), to = 2026-04-25 (today)
        var from = LocalDate.of(2026, Month.MARCH, 6);
        var to = LocalDate.of(2026, Month.APRIL, 25);
        var sampleDates = portfolioInsightsService.generateSampleDates(from, to, DateRange.ALL.targetPoints);

        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.of(from));
        when(dateBalanceServiceMock.findLatestDate()).thenReturn(Optional.of(to));
        when(dateBalanceServiceMock.findByDates(sampleDates))
                .thenReturn(List.of(new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), from)));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isEmpty());

        var inOrder = inOrder(dateBalanceServiceMock);
        inOrder.verify(dateBalanceServiceMock).findEarliestDate();
        inOrder.verify(dateBalanceServiceMock).findLatestDate();
        inOrder.verify(dateBalanceServiceMock).findByDates(sampleDates);
    }

    @Test
    @DisplayName("ALL: should return historical balances spanning all stored history")
    void shouldReturnHistoricalBalancesForAll() {
        // from = 2026-03-06 (today - 50), to = 2026-04-25 (today)
        // totalDays=50, points=20 → sample dates computed by generateSampleDates
        // arsChange = (1500 - 1000) / 1000 * 100 = 50.00
        // usdChange = (15 - 10) / 10 * 100 = 50.00
        // arsDiff = 500.00 | usdDiff = 5.00
        var from = LocalDate.of(2026, Month.MARCH, 6);
        var to = LocalDate.of(2026, Month.APRIL, 25);
        var sampleDates = portfolioInsightsService.generateSampleDates(from, to, DateRange.ALL.targetPoints);
        var oldest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1000.00"), new BigDecimal("10.00"), from);
        var newest = new DateBalanceEntity(UUID.randomUUID(), new BigDecimal("1500.00"), new BigDecimal("15.00"), to);

        when(dateBalanceServiceMock.findEarliestDate()).thenReturn(Optional.of(from));
        when(dateBalanceServiceMock.findLatestDate()).thenReturn(Optional.of(to));
        when(dateBalanceServiceMock.findByDates(sampleDates)).thenReturn(List.of(oldest, newest));

        var result = portfolioInsightsService.retrieveHistoricalBalances(DateRange.ALL);

        assertTrue(result.isPresent());

        var balances = result.get();
        var firstBalance = balances.balances().getFirst();
        var secondBalance = balances.balances().get(1);

        assertEquals(2, balances.balances().size());
        assertEquals(from.toString(), firstBalance.date());
        assertEquals(new BigDecimal("1000.00"), firstBalance.balance().ars());
        assertEquals(new BigDecimal("10.00"), firstBalance.balance().usd());
        assertEquals(to.toString(), secondBalance.date());
        assertEquals(new BigDecimal("1500.00"), secondBalance.balance().ars());
        assertEquals(new BigDecimal("15.00"), secondBalance.balance().usd());

        assertEquals(50.0, balances.change().arsChange());
        assertEquals(50.0, balances.change().usdChange());
        assertEquals(new BigDecimal("500.00"), balances.priceDifference().arsDifference());
        assertEquals(new BigDecimal("5.00"), balances.priceDifference().usdDifference());

        var inOrder = inOrder(dateBalanceServiceMock);
        inOrder.verify(dateBalanceServiceMock).findEarliestDate();
        inOrder.verify(dateBalanceServiceMock).findLatestDate();
        inOrder.verify(dateBalanceServiceMock).findByDates(sampleDates);
    }

    private void verifyFindByDates(DateRange dateRange) {
        var to = LocalDate.now(clock);
        var from = to.minusDays(dateRange.days);
        verifyFindByDates(from, to, dateRange);
    }

    private void verifyFindByDates(LocalDate from, LocalDate to, DateRange dateRange) {
        var sampleDates = portfolioInsightsService.generateSampleDates(from, to, dateRange.targetPoints);
        verify(dateBalanceServiceMock).findByDates(sampleDates);
    }
}
