package com.distasilucas.mapper;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.model.BalanceShare;
import com.distasilucas.model.BrokerCedearBalance;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.BrokerResponse;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.BrokerBalanceResponse;
import com.distasilucas.model.response.insights.BrokerCedearHolding;
import com.distasilucas.model.response.insights.BrokerPortfolioInsightsResponse;
import com.distasilucas.model.response.insights.HistoricalBalanceResponse;
import com.distasilucas.model.response.insights.NetChange;
import com.distasilucas.model.response.insights.PercentageAllocation;
import com.distasilucas.model.response.insights.PercentageChange;
import com.distasilucas.model.response.insights.TopCedearResponse;

import jakarta.enterprise.context.ApplicationScoped;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

@ApplicationScoped
public class PortfolioInsightsMapper {

    public BalanceSummaryResponse toBalanceSummaryResponse(
            BigDecimal totalArs,
            BigDecimal totalUsd,
            BigDecimal netChangeArs,
            BigDecimal netChangeUsd,
            BigDecimal percentChangeArs,
            BigDecimal percentChangeUsd
    ) {
        return new BalanceSummaryResponse(
                new Balance(totalArs, totalUsd),
                new NetChange(netChangeArs, netChangeUsd),
                new PercentageChange(percentChangeArs, percentChangeUsd)
        );
    }

    public TopCedearResponse toTopCedearResponse(BalanceShare share) {
        return toTopCedearResponse(share.name(), share.balance(), share.percentage());
    }

    public TopCedearResponse toTopCedearResponse(String name, BigDecimal balance, BigDecimal percentage) {
        return new TopCedearResponse(
                name,
                balance.setScale(2, RoundingMode.HALF_UP),
                percentage != null ? percentage.doubleValue() : 0.0
        );
    }

    public BrokerBalanceResponse toBrokerBalanceResponse(
            String name,
            BigDecimal arsBalance,
            BigDecimal usdBalance,
            double arsPercentage,
            double usdPercentage
    ) {
        return new BrokerBalanceResponse(
                name,
                new Balance(
                        arsBalance.setScale(2, RoundingMode.HALF_UP),
                        usdBalance.setScale(2, RoundingMode.HALF_UP)
                ),
                new PercentageAllocation(arsPercentage, usdPercentage)
        );
    }

    public BrokerCedearHolding toBrokerCedearHolding(
            BrokerCedearBalance valuation,
            double arsAllocationPercentage,
            double usdAllocationPercentage
    ) {
        return new BrokerCedearHolding(
                valuation.cedear().getTicker(),
                valuation.cedear().getQuantity(),
                new Balance(
                        valuation.ars().setScale(2, RoundingMode.HALF_UP),
                        valuation.usd().setScale(2, RoundingMode.HALF_UP)
                ),
                new PercentageAllocation(arsAllocationPercentage, usdAllocationPercentage)
        );
    }

    public BrokerPortfolioInsightsResponse toBrokerPortfolioInsightsResponse(
            BrokerEntity broker,
            BigDecimal totalArs,
            BigDecimal totalUsd,
            List<BrokerCedearHolding> holdings
    ) {
        return new BrokerPortfolioInsightsResponse(
                new BrokerResponse(broker.getId(), broker.getName()),
                new Balance(
                        totalArs.setScale(2, RoundingMode.HALF_UP),
                        totalUsd.setScale(2, RoundingMode.HALF_UP)
                ),
                holdings
        );
    }

    public HistoricalBalanceResponse.DateBalanceEntry toHistoricalBalanceEntry(DateBalanceEntity dateBalance) {
        return new HistoricalBalanceResponse.DateBalanceEntry(
                dateBalance.getDate().format(DateTimeFormatter.ISO_LOCAL_DATE),
                new Balance(
                        dateBalance.getBalance().setScale(2, RoundingMode.HALF_UP),
                        dateBalance.getUsdBalance().setScale(2, RoundingMode.HALF_UP)
                )
        );
    }

    public HistoricalBalanceResponse toHistoricalBalanceResponse(
            List<HistoricalBalanceResponse.DateBalanceEntry> entries,
            double arsChange,
            double usdChange,
            BigDecimal arsDifference,
            BigDecimal usdDifference
    ) {
        return new HistoricalBalanceResponse(
                entries,
                new HistoricalBalanceResponse.BalanceChange(arsChange, usdChange),
                new HistoricalBalanceResponse.PriceDifference(arsDifference, usdDifference)
        );
    }
}
