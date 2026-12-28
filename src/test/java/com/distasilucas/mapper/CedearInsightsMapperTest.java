package com.distasilucas.mapper;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.AveragePriceResponse;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.HistoricalAverageBuySellPriceResponse;
import com.distasilucas.model.external.HistoricalCedearSummaryResponse;
import com.distasilucas.model.external.HistoricalPnlResponse;
import com.distasilucas.model.external.LastDayChange;
import com.distasilucas.model.external.PnlByCurrency;
import com.distasilucas.model.external.Price;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerHolding;
import com.distasilucas.model.response.insights.CedearChangeResponse;
import com.distasilucas.model.response.insights.CedearDetailsResponse;
import com.distasilucas.model.response.insights.CedearHistoricalSummary;
import com.distasilucas.model.response.insights.CedearInfo;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.HistoricalAverageBuySellPrice;
import com.distasilucas.model.response.insights.HistoricalAveragePrice;
import com.distasilucas.model.response.insights.HistoricalPnl;
import com.distasilucas.model.response.insights.HistoricalPnlByCurrency;
import com.distasilucas.model.response.insights.PercentageChange;
import com.distasilucas.model.response.insights.PercentageAllocation;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CedearInsightsMapperTest {

    private final CedearInsightsMapper mapper = new CedearInsightsMapper();

    @Test
    void shouldMapCedearInsightsWithPricesChangesAndHistoricalSummary() {
        var cedearEntity = cedearEntity();
        var cedear = cedear(
                new Price(new BigDecimal("50000"), new BigDecimal("33")),
                new LastDayChange(new BigDecimal("1.25"), new BigDecimal("0.75"))
        );
        var historicalSummary = new HistoricalCedearSummaryResponse(
                new HistoricalAverageBuySellPriceResponse(
                        new AveragePriceResponse(new BigDecimal("45000"), new BigDecimal("30.50")),
                        new AveragePriceResponse(new BigDecimal("48000"), new BigDecimal("32.50"))
                ),
                new HistoricalPnlResponse(
                        new PnlByCurrency(new BigDecimal("3000"), "6.67", new BigDecimal("5000"), "11.11"),
                        new PnlByCurrency(new BigDecimal("2"), "6.56", new BigDecimal("3.73"), "12.23")
                )
        );
        var expected = new CedearsInsightsResponse(
                "SPY",
                20L,
                new PercentageAllocation(100.0, 100.0),
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33")),
                new PercentageChange(1.25, 0.75),
                20L,
                new CedearHistoricalSummary(
                        new HistoricalAverageBuySellPrice(
                                new HistoricalAveragePrice(new BigDecimal("45000"), new BigDecimal("30.50")),
                                new HistoricalAveragePrice(new BigDecimal("48000"), new BigDecimal("32.50"))
                        ),
                        new HistoricalPnl(
                                new HistoricalPnlByCurrency(new BigDecimal("3000"), "6.67", new BigDecimal("5000"), "11.11"),
                                new HistoricalPnlByCurrency(new BigDecimal("2"), "6.56", new BigDecimal("3.73"), "12.23")
                        )
                )
        );

        var cedearInsights = mapper.toCedearsInsightsResponse(
                cedearEntity,
                cedear,
                new BigDecimal("1000000.00"),
                new BigDecimal("660.00"),
                100.0,
                100.0,
                historicalSummary
        );

        assertEquals(expected, cedearInsights);
    }

    @Test
    void shouldMapNullPricesChangesAndHistoricalSummaryToNullOrZeroResponseFields() {
        var expected = new CedearsInsightsResponse(
                "SPY",
                20L,
                new PercentageAllocation(0.0, 0.0),
                new Balance(null, null),
                new CurrentPrice(null, null),
                new PercentageChange(0.0, 0.0),
                20L,
                null
        );

        var cedearInsights = mapper.toCedearsInsightsResponse(
                cedearEntity(),
                cedear(null, null),
                null,
                null,
                0.0,
                0.0,
                null
        );

        assertEquals(expected, cedearInsights);
    }

    @Test
    void shouldPreserveNullHistoricalSectionsAndValues() {
        var historicalSummaryInput = new HistoricalCedearSummaryResponse(
                new HistoricalAverageBuySellPriceResponse(
                        null,
                        new AveragePriceResponse(new BigDecimal("48000"), new BigDecimal("32.50"))
                ),
                new HistoricalPnlResponse(
                        null,
                        new PnlByCurrency(new BigDecimal("2"), "6.56", new BigDecimal("3.73"), "12.23")
                )
        );
        var expected = new CedearHistoricalSummary(
                new HistoricalAverageBuySellPrice(
                        null,
                        new HistoricalAveragePrice(new BigDecimal("48000"), new BigDecimal("32.50"))
                ),
                new HistoricalPnl(
                        null,
                        new HistoricalPnlByCurrency(new BigDecimal("2"), "6.56", new BigDecimal("3.73"), "12.23")
                )
        );

        var cedearInsights = mapper.toCedearsInsightsResponse(
                cedearEntity(),
                cedear(new Price(new BigDecimal("50000"), new BigDecimal("33")), null),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                0.0,
                0.0,
                historicalSummaryInput
        );
        var historicalSummary = cedearInsights.historicalSummary();

        assertEquals(expected, historicalSummary);
    }

    @Test
    void shouldMapHistoricalSummaryWithBothSectionsMissing() {
        var expected = new CedearHistoricalSummary(null, null);

        var cedearInsights = mapper.toCedearsInsightsResponse(
                cedearEntity(),
                cedear(null, null),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                0.0,
                0.0,
                new HistoricalCedearSummaryResponse(null, null)
        );
        var historicalSummary = cedearInsights.historicalSummary();

        assertEquals(expected, historicalSummary);
    }

    @Test
    void shouldMapCedearDetailsAndBrokerHoldings() {
        var holding = new BrokerHolding(
                UUID.fromString("b1767d88-1f8f-4245-87fc-ac10cb2ffb6c"),
                "Balanz",
                20L,
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                100.0
        );
        var expected = new CedearDetailsResponse(
                new CedearInfo(
                        "SPY",
                        "SPDR S&P 500 ETF Trust",
                        20L,
                        new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33")),
                        new PercentageChange(1.25, 0.75)
                ),
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                List.of(holding)
        );

        var cedearDetails = mapper.toCedearDetailsResponse(
                "SPY",
                cedear(
                        new Price(new BigDecimal("50000"), new BigDecimal("33")),
                        new LastDayChange(new BigDecimal("1.25"), new BigDecimal("0.75"))
                ),
                new BigDecimal("1000000.00"),
                new BigDecimal("660.00"),
                List.of(holding)
        );

        assertEquals(expected, cedearDetails);
    }

    @Test
    void shouldMapCedearDetailsWhenMarketDataIsAbsent() {
        var expected = new CedearDetailsResponse(
                new CedearInfo(
                        "SPY",
                        "SPDR S&P 500 ETF Trust",
                        20L,
                        new CurrentPrice(null, null),
                        new PercentageChange(0.0, 0.0)
                ),
                new Balance(BigDecimal.ZERO, BigDecimal.ZERO),
                Collections.emptyList()
        );

        var cedearDetails = mapper.toCedearDetailsResponse(
                "SPY",
                cedear(null, null),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                Collections.emptyList()
        );

        assertEquals(expected, cedearDetails);
    }

    @Test
    void shouldPreserveCurrencySpecificNullsInCedearDetails() {
        var expected = new CedearInfo(
                "SPY",
                "SPDR S&P 500 ETF Trust",
                20L,
                new CurrentPrice(null, new BigDecimal("33")),
                new PercentageChange(0.0, 0.75)
        );

        var cedearDetails = mapper.toCedearDetailsResponse(
                "SPY",
                cedear(
                        new Price(null, new BigDecimal("33")),
                        new LastDayChange(null, new BigDecimal("0.75"))
                ),
                BigDecimal.ZERO,
                new BigDecimal("660.00"),
                Collections.emptyList()
        );

        assertEquals(expected, cedearDetails.cedearInfo());
    }

    @Test
    void shouldMapBrokerHoldingFieldsAndBalances() {
        var cedearEntity = cedearEntity();
        var expected = new BrokerHolding(
                cedearEntity.getBroker().getId(),
                "Balanz",
                20L,
                new Balance(new BigDecimal("1000000.00"), new BigDecimal("660.00")),
                100.0
        );

        var brokerHolding = mapper.toBrokerHolding(
                cedearEntity,
                new BigDecimal("1000000.00"),
                new BigDecimal("660.00"),
                100.0
        );

        assertEquals(expected, brokerHolding);
    }

    @Test
    void shouldMapBothCurrenciesForCedearChange() {
        var cedear = cedear(
                new Price(new BigDecimal("50000"), new BigDecimal("33")),
                new LastDayChange(new BigDecimal("1.25"), new BigDecimal("0.75"))
        );
        var expected = new CedearChangeResponse(
                "SPY",
                new PercentageChange(1.25, 0.75),
                new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33"))
        );

        var cedearChange = mapper.toCedearChangeResponse(cedear);

        assertEquals(expected, cedearChange);
    }

    @Test
    void shouldDefaultMissingCurrencyChangeAndPriceToZeroAndNull() {
        var cedear = cedear(
                new Price(null, new BigDecimal("33")),
                new LastDayChange(null, new BigDecimal("2.5"))
        );
        var expected = new CedearChangeResponse(
                "SPY",
                new PercentageChange(0.0, 2.5),
                new CurrentPrice(null, new BigDecimal("33"))
        );

        var cedearChange = mapper.toCedearChangeResponse(cedear);

        assertEquals(expected, cedearChange);
    }

    @Test
    void shouldReturnNullCurrentPriceWhenPriceObjectIsAbsent() {
        var cedear = cedear(null, null);
        var expected = new CedearChangeResponse(
                "SPY",
                new PercentageChange(0.0, 0.0),
                new CurrentPrice(null, null)
        );

        var cedearChange = mapper.toCedearChangeResponse(cedear);

        assertEquals(expected, cedearChange);
    }

    @Test
    void shouldPreserveSelectedPriceWhenDayChangeIsAbsent() {
        var cedear = cedear(new Price(new BigDecimal("50000"), new BigDecimal("33")), null);
        var expected = new CedearChangeResponse(
                "SPY",
                new PercentageChange(0.0, 0.0),
                new CurrentPrice(new BigDecimal("50000"), new BigDecimal("33"))
        );

        var cedearChange = mapper.toCedearChangeResponse(cedear);

        assertEquals(expected, cedearChange);
    }

    private CedearEntity cedearEntity() {
        var broker = new BrokerEntity(UUID.randomUUID(), "Balanz");
        return new CedearEntity(UUID.randomUUID(), "SPY", 20L, broker);
    }

    private CedearClientResponse cedear(Price price, LastDayChange lastDayChange) {
        return new CedearClientResponse(
                "SPY",
                "SPDR S&P 500 ETF Trust",
                price,
                lastDayChange,
                20L,
                "RAVA",
                null
        );
    }
}
