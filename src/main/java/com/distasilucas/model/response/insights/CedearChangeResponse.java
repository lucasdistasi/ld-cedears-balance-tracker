package com.distasilucas.model.response.insights;

public record CedearChangeResponse(
        String id,
        double percentageChange24h,
        String currentPrice
) {
}
