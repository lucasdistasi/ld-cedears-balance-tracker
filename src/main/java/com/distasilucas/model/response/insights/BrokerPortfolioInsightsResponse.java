package com.distasilucas.model.response.insights;

import com.distasilucas.model.response.BrokerResponse;

import java.util.List;

public record BrokerPortfolioInsightsResponse(
        BrokerResponse broker,
        Balance balance,
        List<BrokerCedearHolding> cedears
) {
}
