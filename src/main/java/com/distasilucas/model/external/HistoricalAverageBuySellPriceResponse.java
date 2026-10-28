package com.distasilucas.model.external;

public record HistoricalAverageBuySellPriceResponse(
        AveragePriceResponse averageBuyPrice,
        AveragePriceResponse averageSellPrice
) {
}
