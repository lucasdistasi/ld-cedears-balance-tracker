package com.distasilucas.model.response.insights;

public record CedearsInsightsResponse(
        String ticker,
        Long quantity,
        PercentageAllocation percentage,
        Balance balance,
        CurrentPrice currentPrice,
        PercentageChange lastDayPercentageChange,
        Long ratio,
        CedearHistoricalSummary historicalSummary
) {
}
