package com.distasilucas.model.response.insights;

import com.distasilucas.model.response.BrokerSummary;

import java.util.List;

public record BrokerPortfolioInsightsResponse(
        BrokerSummary broker,
        Balance balance,
        List<BrokerCedearHolding> cedears
) {
}
