package com.distasilucas.model.response.insights;

public record CedearInfo(
        String ticker,
        String name,
        Long ratio,
        CurrentPrice price,
        PercentageChange lastDayChange
) {
}
