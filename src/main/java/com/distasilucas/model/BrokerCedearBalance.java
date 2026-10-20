package com.distasilucas.model;

import com.distasilucas.entity.CedearEntity;

import java.math.BigDecimal;

public record BrokerCedearBalance(
        CedearEntity cedear,
        BigDecimal ars,
        BigDecimal usd
) {
}
