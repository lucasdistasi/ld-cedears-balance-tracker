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
            var arsPrice = "0";
            var usdPrice = "0";

            if (cedearPrice != null && cedearPrice.price() != null) {
                arsPrice = cedearPrice.price().ars();
                usdPrice = cedearPrice.price().usd();

                if (arsPrice == null) {
                    log.warn("ARS price missing for ticker {}, defaulting to 0", cedear.getTicker());
                    arsPrice = "0";
                }

                if (usdPrice == null) {
                    log.warn("USD price missing for ticker {}, defaulting to 0", cedear.getTicker());
                    usdPrice = "0";
                }
            } else {
                log.warn("No price data found for ticker {}, defaulting to 0", cedear.getTicker());
            }

            var cedearQuantity = BigDecimal.valueOf(cedear.getQuantity());
            arsTotalBalance = arsTotalBalance.add(new BigDecimal(arsPrice).multiply(cedearQuantity));
            usdTotalBalance = usdTotalBalance.add(new BigDecimal(usdPrice).multiply(cedearQuantity));
        }

        arsTotalBalance = arsTotalBalance.setScale(2, RoundingMode.HALF_UP);
        usdTotalBalance = usdTotalBalance.setScale(2, RoundingMode.HALF_UP);

        return new AbstractMap.SimpleImmutableEntry<>(arsTotalBalance, usdTotalBalance);
    }
}
