package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.LastDayPercentageChange;
import com.distasilucas.service.external.CedearsServiceClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@ApplicationScoped
public class InsightsService {

    private final CedearService cedearService;
    private final CedearsServiceClient cedearsServiceClient;

    @Inject
    public InsightsService(
            CedearService cedearService,
            CedearsServiceClient cedearsServiceClient
    ) {
        this.cedearService = cedearService;
        this.cedearsServiceClient = cedearsServiceClient;
    }

    public List<CedearsInsightsResponse> retrieveAllCedearsInsights() {
        log.info("Retrieving all cedears insights");
        var cedears = cedearService.findAll();

        if (cedears.isEmpty()) {
            return Collections.emptyList();
        }

        var ownedCedearsIds = cedears.stream()
                .map(CedearEntity::getTicker)
                .collect(Collectors.toUnmodifiableSet());
        var cedearsMap = cedearsServiceClient.findAllByTickers(ownedCedearsIds)
                .stream()
                .collect(Collectors.toMap(CedearClientResponse::ticker, Function.identity()));
        var totalBalance = calculateTotalBalances(cedears, cedearsMap);

        return cedears.stream()
                .map(ownedCedear -> {
                    var cedear = cedearsMap.get(ownedCedear.getTicker());
                    var price = cedear.price();
                    var lastDayChange = cedear.lastDayChange();
                    var cedearArsBalance = calculateBalance(price.ars(), ownedCedear.getQuantity());
                    var cedearUsdBalance = calculateBalance(price.usd(), ownedCedear.getQuantity());
                    var percentage = calculatePercentage(cedearUsdBalance, totalBalance.getValue());

                    return new CedearsInsightsResponse(
                            ownedCedear.getTicker(),
                            ownedCedear.getQuantity(),
                            percentage,
                            new Balance(cedearArsBalance, cedearUsdBalance),
                            new CurrentPrice(price.ars(), price.usd()),
                            new LastDayPercentageChange(lastDayChange.ars(), lastDayChange.usd()),
                            cedear.ratio()
                    );
                })
                .sorted(Comparator.comparing(response -> new BigDecimal(response.balance().usd()), Comparator.reverseOrder()))
                .toList();
    }

    public Map.Entry<BigDecimal, BigDecimal> calculateTotalBalances(List<CedearEntity> userCedears, Map<String, CedearClientResponse> cedearsMap) {
        var arsTotalBalance = BigDecimal.ZERO;
        var usdTotalBalance = BigDecimal.ZERO;

        for (var cedear : userCedears) {
            var cedearPrice = cedearsMap.get(cedear.getTicker());
            var arsBalance = new BigDecimal(cedearPrice.price().ars())
                    .multiply(BigDecimal.valueOf(cedear.getQuantity()));
            var usdBalance = new BigDecimal(cedearPrice.price().usd())
                    .multiply(BigDecimal.valueOf(cedear.getQuantity()));

            arsTotalBalance = arsTotalBalance.add(arsBalance);
            usdTotalBalance = usdTotalBalance.add(usdBalance);
        }

        arsTotalBalance = arsTotalBalance.setScale(2, RoundingMode.HALF_UP);
        usdTotalBalance = usdTotalBalance.setScale(2, RoundingMode.HALF_UP);

        return new AbstractMap.SimpleImmutableEntry<>(arsTotalBalance, usdTotalBalance);
    }

    private BigDecimal calculateBalance(String price, Long quantity) {
        return new BigDecimal(price)
                .multiply(new BigDecimal(quantity))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private double calculatePercentage(BigDecimal cedearUSDBalance, BigDecimal totalUSDBalance) {
        return cedearUSDBalance
                .multiply(new BigDecimal("100"))
                .divide(totalUSDBalance, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
