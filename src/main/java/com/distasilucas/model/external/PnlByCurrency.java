package com.distasilucas.model.external;

import java.math.BigDecimal;

public record PnlByCurrency(
        BigDecimal realizedNet,
        String realizedPct,
        BigDecimal unrealizedNet,
        String unrealizedPct
) {
}
