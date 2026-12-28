package com.distasilucas.mapper;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.AveragePriceResponse;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.HistoricalCedearSummaryResponse;
import com.distasilucas.model.external.PnlByCurrency;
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
import com.distasilucas.model.response.insights.PercentageAllocation;
import com.distasilucas.model.response.insights.PercentageChange;
import jakarta.enterprise.context.ApplicationScoped;

import java.math.BigDecimal;
import java.util.List;

@ApplicationScoped
public class CedearInsightsMapper {

    public CedearsInsightsResponse toCedearsInsightsResponse(
            CedearEntity ownedCedear,
            CedearClientResponse cedear,
            BigDecimal arsBalance,
            BigDecimal usdBalance,
            double arsPercentage,
            double usdPercentage,
            HistoricalCedearSummaryResponse historicalSummary
    ) {
        return new CedearsInsightsResponse(
                ownedCedear.getTicker(),
                ownedCedear.getQuantity(),
                new PercentageAllocation(arsPercentage, usdPercentage),
                new Balance(arsBalance, usdBalance),
                toCurrentPrice(cedear),
                toPercentageChange(cedear),
                cedear.ratio(),
                toCedearHistoricalSummary(historicalSummary)
        );
    }

    public CedearDetailsResponse toCedearDetailsResponse(
            String ticker,
            CedearClientResponse cedear,
            BigDecimal arsBalance,
            BigDecimal usdBalance,
            List<BrokerHolding> brokers
    ) {
        return new CedearDetailsResponse(
                toCedearInfo(ticker, cedear),
                new Balance(arsBalance, usdBalance),
                brokers
        );
    }

    public BrokerHolding toBrokerHolding(
            CedearEntity cedear,
            BigDecimal arsBalance,
            BigDecimal usdBalance,
            double percentage
    ) {
        return new BrokerHolding(
                cedear.getBroker().getId(),
                cedear.getBroker().getName(),
                cedear.getQuantity(),
                new Balance(arsBalance, usdBalance),
                percentage
        );
    }

    public CedearChangeResponse toCedearChangeResponse(CedearClientResponse cedear) {
        var lastDayChange = cedear.lastDayChange();
        var price = cedear.price();

        return new CedearChangeResponse(
                cedear.ticker(),
                new PercentageChange(
                        lastDayChange != null ? lastDayChange.ars() : null,
                        lastDayChange != null ? lastDayChange.usd() : null
                ),
                new CurrentPrice(
                        price != null ? price.ars() : null,
                        price != null ? price.usd() : null
                )
        );
    }

    private CedearInfo toCedearInfo(String ticker, CedearClientResponse cedear) {
        return new CedearInfo(
                ticker,
                cedear.name(),
                cedear.ratio(),
                toCurrentPrice(cedear),
                toPercentageChange(cedear)
        );
    }

    private CurrentPrice toCurrentPrice(CedearClientResponse cedear) {
        var price = cedear.price();
        return new CurrentPrice(
                price != null ? price.ars() : null,
                price != null ? price.usd() : null
        );
    }

    private PercentageChange toPercentageChange(CedearClientResponse cedear) {
        var lastDayChange = cedear.lastDayChange();
        return new PercentageChange(
                lastDayChange != null ? lastDayChange.ars() : null,
                lastDayChange != null ? lastDayChange.usd() : null
        );
    }

    private CedearHistoricalSummary toCedearHistoricalSummary(HistoricalCedearSummaryResponse summary) {
        if (summary == null) {
            return null;
        }

        var averageBuySellPrice = summary.averageBuySellPrice();
        var historicalPnl = summary.historicalPnl();

        return new CedearHistoricalSummary(
                averageBuySellPrice == null ? null : new HistoricalAverageBuySellPrice(
                        toHistoricalAveragePrice(averageBuySellPrice.averageBuyPrice()),
                        toHistoricalAveragePrice(averageBuySellPrice.averageSellPrice())
                ),
                historicalPnl == null ? null : new HistoricalPnl(
                        toHistoricalPnlByCurrency(historicalPnl.ars()),
                        toHistoricalPnlByCurrency(historicalPnl.usd())
                )
        );
    }

    private HistoricalAveragePrice toHistoricalAveragePrice(AveragePriceResponse averagePrice) {
        return averagePrice == null ? null : new HistoricalAveragePrice(averagePrice.ars(), averagePrice.usd());
    }

    private HistoricalPnlByCurrency toHistoricalPnlByCurrency(PnlByCurrency pnlByCurrency) {
        return pnlByCurrency == null ? null : new HistoricalPnlByCurrency(
                pnlByCurrency.realizedNet(),
                pnlByCurrency.realizedPct(),
                pnlByCurrency.unrealizedNet(),
                pnlByCurrency.unrealizedPct()
        );
    }
}
