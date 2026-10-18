package com.distasilucas.model;

import java.math.BigDecimal;

public record BalanceShare(String name, BigDecimal balance, BigDecimal percentage) {
}
