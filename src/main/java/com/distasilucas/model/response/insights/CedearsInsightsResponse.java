package com.distasilucas.model.response.insights;

public record CedearsInsightsResponse(
        String ticker,
        Long quantity,
        double percentage,
        Balance balance,
        CurrentPrice currentPrice,
        LastDayPercentageChange lastDayPercentageChange,
        Long ratio
) {
}
