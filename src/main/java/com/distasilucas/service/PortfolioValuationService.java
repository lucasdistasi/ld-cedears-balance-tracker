package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.CedearClientResponse;

import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.AbstractMap;
import java.util.List;
import java.util.Map;

@Slf4j
@ApplicationScoped
public class PortfolioValuationService {

    public Map.Entry<BigDecimal, BigDecimal> calculateTotalBalances(List<CedearEntity> userCedears, Map<String, CedearClientResponse> cedearsMap) {
        var arsTotalBalance = BigDecimal.ZERO;
        var usdTotalBalance = BigDecimal.ZERO;

        for (var cedear : userCedears) {
            var cedearPrice = cedearsMap.get(cedear.getTicker());
            var arsPrice = BigDecimal.ZERO;
            var usdPrice = BigDecimal.ZERO;

            if (cedearPrice != null && cedearPrice.price() != null) {
                arsPrice = cedearPrice.price().ars();
                usdPrice = cedearPrice.price().usd();

                if (arsPrice == null) {
                    log.warn("ARS price missing for ticker {}, defaulting to 0", cedear.getTicker());
                    arsPrice = BigDecimal.ZERO;
                }

                if (usdPrice == null) {
                    log.warn("USD price missing for ticker {}, defaulting to 0", cedear.getTicker());
                    usdPrice = BigDecimal.ZERO;
                }
            } else {
                log.warn("No price data found for ticker {}, defaulting to 0", cedear.getTicker());
            }

            var cedearQuantity = BigDecimal.valueOf(cedear.getQuantity());
            arsTotalBalance = arsTotalBalance.add(arsPrice.multiply(cedearQuantity));
            usdTotalBalance = usdTotalBalance.add(usdPrice.multiply(cedearQuantity));
        }

        arsTotalBalance = arsTotalBalance.setScale(2, RoundingMode.HALF_UP);
        usdTotalBalance = usdTotalBalance.setScale(2, RoundingMode.HALF_UP);

        return new AbstractMap.SimpleImmutableEntry<>(arsTotalBalance, usdTotalBalance);
    }
}
