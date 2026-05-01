package com.distasilucas.model.response.insights;

public record TopCedearResponse(
        String ticker,
        String balance,
        double percentage
) {
}

