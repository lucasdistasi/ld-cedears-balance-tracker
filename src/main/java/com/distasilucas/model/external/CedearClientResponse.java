package com.distasilucas.model.external;

import java.time.LocalDateTime;

public record CedearClientResponse(
        String ticker,
        String name,
        Price price,
        LastDayChange lastDayChange,
        Long ratio,
        String lastUpdatedBy,
        LocalDateTime lastUpdatedAt
) {
}
