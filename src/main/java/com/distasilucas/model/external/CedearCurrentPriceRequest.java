package com.distasilucas.model.external;

import java.math.BigDecimal;

public record CedearCurrentPriceRequest(
        BigDecimal currentArsPrice,
        BigDecimal currentUsdPrice
) {
}
