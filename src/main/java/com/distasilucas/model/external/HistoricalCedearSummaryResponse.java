package com.distasilucas.model.external;

public record HistoricalCedearSummaryResponse(
        HistoricalAverageBuySellPriceResponse averageBuySellPrice,
        HistoricalPnlResponse historicalPnl
) {
}
