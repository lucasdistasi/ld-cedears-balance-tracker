package com.distasilucas.model;

import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.request.TransactionRequest;

import java.math.BigDecimal;

public record TransactionContext(
        String idempotencyKey,
        TransactionRequest request,
        Broker broker,
        CedearClientResponse cedear,
        BigDecimal ccl
) {
}
