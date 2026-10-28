package com.distasilucas.model.external;

public record HistoricalPnlResponse(
        PnlByCurrency ars,
        PnlByCurrency usd
) {
}
