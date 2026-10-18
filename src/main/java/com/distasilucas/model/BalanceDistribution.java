package com.distasilucas.model;

import java.math.BigDecimal;
import java.util.List;

public record BalanceDistribution(List<BalanceShare> shares, BigDecimal total) {
}
