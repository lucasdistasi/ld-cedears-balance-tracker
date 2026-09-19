package com.distasilucas.model.external;

import java.math.BigDecimal;

public record DollarResponse(
        String type,
        String date,
        BigDecimal buyPrice,
        BigDecimal sellPrice
) {
}
