package com.distasilucas.model.response.insights;

public record CedearHistoricalSummary(
        HistoricalAverageBuySellPrice averageBuySellPrice,
        HistoricalPnl historicalPnl
) {
}
