package com.distasilucas.model.response.insights;

public record CedearChangeResponse(
        String id,
        PercentageChange percentageChange24h,
        CurrentPrice currentPrice
) {
}
