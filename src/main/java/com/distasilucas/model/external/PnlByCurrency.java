package com.distasilucas.model.external;

public record PnlByCurrency(
        String realizedNet,
        String realizedPct,
        String unrealizedNet,
        String unrealizedPct
) {
}
