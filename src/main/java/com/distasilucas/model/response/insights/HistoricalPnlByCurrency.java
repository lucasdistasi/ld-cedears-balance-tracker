package com.distasilucas.model.response.insights;

public record HistoricalPnlByCurrency(
        String realizedNet,
        String realizedPct,
        String unrealizedNet,
        String unrealizedPct
) {
}
