package com.distasilucas.model.response.insights;

public record CedearInfo(
        String ticker,
        CurrentPrice price,
        PercentageChange lastDayChange
) {
}

