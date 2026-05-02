package com.distasilucas.model.response.insights;

import java.util.List;

public record CedearDetailsResponse(
        CedearInfo cedearInfo,
        Balance balance,
        List<BrokerHolding> brokers
) {
}

