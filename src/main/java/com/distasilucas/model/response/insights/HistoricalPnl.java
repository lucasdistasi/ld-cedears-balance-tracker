package com.distasilucas.model.response.insights;

public record HistoricalPnl(
        HistoricalPnlByCurrency ars,
        HistoricalPnlByCurrency usd
) {
}
