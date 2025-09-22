package com.distasilucas.model.external;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Cedear(
        String ticker,
        String price,
        BigDecimal lastDayChange,
        Long ratio,
        String lastUpdatedBy,
        LocalDateTime lastUpdatedAt
) {
}
