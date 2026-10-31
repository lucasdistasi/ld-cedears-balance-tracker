package com.distasilucas.model.response.insights;

public record HistoricalAverageBuySellPrice(
        HistoricalAveragePrice averageBuyPrice,
        HistoricalAveragePrice averageSellPrice
) {
}
