package com.distasilucas.mapper;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.model.BalanceShare;
import com.distasilucas.model.Broker;
import com.distasilucas.model.BrokerCedearBalance;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.BrokerSummary;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerBalanceResponse;
import com.distasilucas.model.response.insights.BrokerCedearHolding;
import com.distasilucas.model.response.insights.BrokerPortfolioInsightsResponse;
import com.distasilucas.model.response.insights.HistoricalBalanceResponse;
import com.distasilucas.model.response.insights.NetChange;
import com.distasilucas.model.response.insights.PercentageAllocation;
import com.distasilucas.model.response.insights.PercentageChange;
import com.distasilucas.model.response.insights.TopCedearResponse;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PortfolioInsightsMapperTest {

    private final PortfolioInsightsMapper mapper = new PortfolioInsightsMapper();

    @Test
    void shouldMapBalanceSummary() {
        var expected = new BalanceSummaryResponse(
                new Balance(new BigDecimal("1000.00"), new BigDecimal("10.00")),
                new NetChange(new BigDecimal("100.00"), new BigDecimal("1.00")),
                new PercentageChange(11.11, 10.0)
        );

        var balanceSummary = mapper.toBalanceSummaryResponse(
                new BigDecimal("1000.00"),
                new BigDecimal("10.00"),
                new BigDecimal("100.00"),
                new BigDecimal("1.00"),
                new BigDecimal("11.11"),
                new BigDecimal("10.00")
        );

        assertEquals(expected, balanceSummary);
    }

    @Test
    void shouldMapTopCedearAndRoundBalanceToTwoPlaces() {
        var expectedSpy = new TopCedearResponse("SPY", new BigDecimal("123.46"), 7.5);

        var topCedear = mapper.toTopCedearResponse(
                new BalanceShare("SPY", new BigDecimal("123.455"), new BigDecimal("7.5"))
        );

        assertEquals(expectedSpy, topCedear);
    }

    @Test
    void shouldMapOthersTopCedearWithZeroBalance() {
        var expectedOthers = new TopCedearResponse("Others", new BigDecimal("0.00"), 0.0);

        var others = mapper.toTopCedearResponse("Others", BigDecimal.ZERO, BigDecimal.ZERO);

        assertEquals(expectedOthers, others);
    }

    @Test
    void shouldMapBrokerBalanceAndRoundBalanceToTwoPlaces() {
        var expected = new BrokerBalanceResponse(
                "Balanz",
                new Balance(new BigDecimal("45.68"), new BigDecimal("12.35")),
                new PercentageAllocation(12.5, 50.0)
        );

        var brokerBalance = mapper.toBrokerBalanceResponse(
                "Balanz",
                new BigDecimal("45.675"),
                new BigDecimal("12.345"),
                12.5,
                50.0
        );

        assertEquals(expected, brokerBalance);
    }

    @Test
    void shouldMapBrokerCedearHoldingAndRoundBothCurrencyBalances() {
        var broker = new BrokerEntity(UUID.randomUUID(), "Balanz");
        var cedear = new CedearEntity(UUID.randomUUID(), "SPY", 20L, broker);
        var valuation = new BrokerCedearBalance(
                cedear,
                new BigDecimal("123.455"),
                new BigDecimal("12.345")
        );
        var expected = new BrokerCedearHolding(
                "SPY",
                20L,
                new Balance(new BigDecimal("123.46"), new BigDecimal("12.35")),
                new PercentageAllocation(75.5, 50.0)
        );

        var brokerCedearHolding = mapper.toBrokerCedearHolding(valuation, 75.5, 50.0);

        assertEquals(expected, brokerCedearHolding);
    }

    @Test
    void shouldMapBrokerPortfolioAndRoundTotalBalances() {
        var broker = new Broker(UUID.randomUUID(), "Balanz");
        var holding = new BrokerCedearHolding(
                "SPY",
                20L,
                new Balance(new BigDecimal("100.00"), new BigDecimal("10.00")),
                new PercentageAllocation(100.0, 100.0)
        );
        var expected = new BrokerPortfolioInsightsResponse(
                new BrokerSummary(broker.id(), "Balanz"),
                new Balance(new BigDecimal("100.01"), new BigDecimal("10.01")),
                List.of(holding)
        );

        var brokerPortfolio = mapper.toBrokerPortfolioInsightsResponse(
                broker,
                new BigDecimal("100.005"),
                new BigDecimal("10.005"),
                List.of(holding)
        );

        assertEquals(expected, brokerPortfolio);
    }

    @Test
    void shouldMapHistoricalBalanceEntryWithIsoDateAndRoundedBalances() {
        var dateBalance = new DateBalanceEntity(
                UUID.randomUUID(),
                new BigDecimal("123.456"),
                new BigDecimal("45.674"),
                LocalDate.of(2026, 4, 25)
        );
        var expected = new HistoricalBalanceResponse.DateBalanceEntry(
                "2026-04-25",
                new Balance(new BigDecimal("123.46"), new BigDecimal("45.67"))
        );

        var historicalBalanceEntry = mapper.toHistoricalBalanceEntry(dateBalance);

        assertEquals(expected, historicalBalanceEntry);
    }

    @Test
    void shouldMapHistoricalBalanceSummaryChangesAndDifferences() {
        var entry = new HistoricalBalanceResponse.DateBalanceEntry("2026-04-25", new Balance(new BigDecimal("100.00"), new BigDecimal("10.00")));
        var expected = new HistoricalBalanceResponse(
                List.of(entry),
                new HistoricalBalanceResponse.BalanceChange(12.5, -2.0),
                new HistoricalBalanceResponse.PriceDifference(new BigDecimal("25.00"), new BigDecimal("-1.00"))
        );

        var historicalBalance = mapper.toHistoricalBalanceResponse(
                List.of(entry),
                12.5,
                -2.0,
                new BigDecimal("25.00"),
                new BigDecimal("-1.00")
        );

        assertEquals(expected, historicalBalance);
    }
}
