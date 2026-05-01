package com.distasilucas.resource;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.repository.BrokerRepository;
import com.distasilucas.repository.CedearRepository;
import com.distasilucas.service.CacheService;
import com.distasilucas.service.external.CedearsServiceClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static com.distasilucas.service.TestUtils.BROKER_ID;
import static com.distasilucas.service.TestUtils.CEDEAR_ID;
import static com.distasilucas.service.TestUtils.cedear;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestProfile(NoInfraProfile.class)
class InsightsResourceIT {

    @Inject
    BrokerRepository brokerRepository;

    @Inject
    CedearRepository cedearRepository;

    @Inject
    CacheService cacheService;

    @Inject
    ObjectMapper objectMapper;

    @InjectMock
    CedearsServiceClient cedearsServiceClient;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            cedearRepository.deleteAll();
            brokerRepository.deleteAll();
        });
        cacheService.invalidateAllBrokersCache();
    }

    @Test
    void shouldReturnOkWithCedearsInsights() throws Exception {
        // seed broker and cedear
        QuarkusTransaction.requiringNew().run(() -> {
            var broker = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(broker);
            var cedear = new CedearEntity(CEDEAR_ID, "SPY", 20L, broker);
            cedearRepository.persist(cedear);
        });

        var expectedJson = """
                [
                  {
                    "ticker": "SPY",
                    "quantity": 20,
                    "percentage": 100.0,
                    "balance": {
                      "ars": "1000000.00",
                      "usd": "660.00"
                    },
                    "currentPrice": {
                      "ars": "50000",
                      "usd": "33"
                    },
                    "lastDayPercentageChange": {
                      "ars": 1.25,
                      "usd": 0.75
                    },
                    "ratio": 20
                  }
                ]
                """;

        when(cedearsServiceClient.findAllByTickers(anyCollection())).thenReturn(List.of(cedear()));

        // retrieve cedears insights
        var getResponse = given()
                .when()
                .get("/api/v1/insights/cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithEmptyCedearsInsights() throws Exception {
        var getResponse = given()
                .when()
                .get("/api/v1/insights/cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree("[]"), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithTotalBalance() throws Exception {
        // seed broker and cedear (SPY qty=20)
        QuarkusTransaction.requiringNew().run(() -> {
            var broker = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(broker);
            var cedear = new CedearEntity(CEDEAR_ID, "SPY", 20L, broker);
            cedearRepository.persist(cedear);
        });

        // SPY: ars=50000, usd=33, qty=20 → totalArs=1000000.00, totalUsd=660.00
        // no DateBalanceEntity for yesterday in DB → lastDayChange = 100.0 / 100.0
        when(cedearsServiceClient.retrieveCedearPrices(anyCollection()))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33"))));

        var expectedJson = """
                {
                  "totalBalance": {
                    "ars": "1000000.00",
                    "usd": "660.00"
                  },
                  "lastDayChange": {
                    "ars": 100.0,
                    "usd": 100.0
                  },
                  "lastDayMoneyChange": {
                    "ars": "1000000.00",
                    "usd": "660.00"
                  }
                }
                """;

        var response = given()
                .when()
                .get("/api/v1/insights/balance")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    void shouldReturnOkWithZeroTotalBalanceWhenNoCedears() throws Exception {
        // no cedears in DB → service returns BalanceSummaryResponse.zero()
        var expectedJson = """
                {
                  "totalBalance": {
                    "ars": "0",
                    "usd": "0"
                  },
                  "lastDayChange": {
                    "ars": 0.0,
                    "usd": 0.0
                  },
                  "lastDayMoneyChange": {
                    "ars": "0",
                    "usd": "0"
                  }
                }
                """;

        var response = given()
                .when()
                .get("/api/v1/insights/balance")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    void shouldReturnOkWithTop24hGainer() throws Exception {
        // seed broker and cedear
        QuarkusTransaction.requiringNew().run(() -> {
            var broker = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(broker);
            var cedear = new CedearEntity(CEDEAR_ID, "SPY", 20L, broker);
            cedearRepository.persist(cedear);
        });

        var topGainer = new CedearTopGainerResponse(
                new CedearSummaryResponse("SPY", new BigDecimal("50000"), new BigDecimal("1.25")),
                new CedearSummaryResponse("AAPL", new BigDecimal("33"), new BigDecimal("0.75"))
        );
        when(cedearsServiceClient.findTop24hGainer(anyList())).thenReturn(topGainer);

        var expectedJson = """
                {
                  "arsGainer": {
                    "ticker": "SPY",
                    "price": 50000,
                    "lastDayChange": 1.25
                  },
                  "usdGainer": {
                    "ticker": "AAPL",
                    "price": 33,
                    "lastDayChange": 0.75
                  }
                }
                """;

        var getResponse = given()
                .when()
                .get("/api/v1/insights/gainer")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnNoContentWhenNoCedearsOwnedForTop24hGainer() {
        var getResponse = given()
                .when()
                .get("/api/v1/insights/gainer")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
    }
}
