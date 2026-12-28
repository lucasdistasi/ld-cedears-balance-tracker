package com.distasilucas.resource;

import com.distasilucas.AbstractRedisIntegrationTest;
import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.model.DateRange;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.external.LastDayChange;
import com.distasilucas.model.external.Price;
import com.distasilucas.repository.BrokerRepository;
import com.distasilucas.repository.CedearRepository;
import com.distasilucas.repository.DateBalanceRepository;
import com.distasilucas.service.CacheService;
import com.distasilucas.service.external.CedearsServiceClient;
import com.distasilucas.service.external.TransactionServiceClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import io.quarkus.cache.CacheManager;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static com.distasilucas.service.TestUtils.BROKER_ID;
import static com.distasilucas.service.TestUtils.CEDEAR_ID;
import static com.distasilucas.service.TestUtils.cedear;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.when;

@QuarkusTest
class InsightsResourceIT extends AbstractRedisIntegrationTest {

    @Inject
    BrokerRepository brokerRepository;

    @Inject
    CedearRepository cedearRepository;

    @Inject
    DateBalanceRepository dateBalanceRepository;

    @Inject
    CacheManager cacheManager;

    @Inject
    CacheService cacheService;

    @Inject
    Clock clock;

    @Inject
    ObjectMapper objectMapper;

    @InjectMock
    CedearsServiceClient cedearsServiceClient;

    @InjectMock
    TransactionServiceClient transactionServiceClient;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            cedearRepository.deleteAll();
            brokerRepository.deleteAll();
            dateBalanceRepository.deleteAll();
        });

        cacheManager.getCache("find-all-brokers-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-all-cedears-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-balance-summary-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-top-gainer-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-top-cedears-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-brokers-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-broker-portfolio-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-cedear-details-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-historical-balance-cache").orElseThrow().invalidateAll();
        cacheManager.getCache("insights-cedears-change-cache").orElseThrow().invalidateAll();
    }

    @Test
    void shouldExposeMonetaryFieldsAsStringsInOpenApi() {
        var response = given()
                .accept("application/json")
                .when()
                .get("/q/openapi?format=JSON")
                .then()
                .statusCode(200)
                .extract()
                .asString();
        var schemas = objectMapper.readTree(response).get("components").get("schemas");

        assertStringSchema(schemas.get("Balance").get("properties").get("ars"));
        assertStringSchema(schemas.get("CurrentPrice").get("properties").get("usd"));
        assertStringSchema(schemas.get("HistoricalAveragePrice").get("properties").get("ars"));
        assertStringSchema(schemas.get("HistoricalPnlByCurrency").get("properties").get("realizedNet"));
        assertStringSchema(schemas.get("PriceDifference").get("properties").get("arsDifference"));
        assertStringSchema(schemas.get("TopCedearResponse").get("properties").get("balance"));
        assertStringSchema(schemas.get("CedearSummaryResponse").get("properties").get("price"));
    }

    @Test
    void shouldReturnOkWithCedearsInsights() {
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
                    "percentage": {
                      "ars": 100.0,
                      "usd": 100.0
                    },
                    "balance": {
                      "ars": "1000000",
                      "usd": "660"
                    },
                    "currentPrice": {
                      "ars": "50000",
                      "usd": "33"
                    },
                    "lastDayPercentageChange": {
                      "ars": 1.25,
                      "usd": 0.75
                    },
                    "ratio": 20,
                    "historicalSummary": null
                  }
                ]
                """;

        when(cedearsServiceClient.findAllByTickers(anyCollection())).thenReturn(List.of(cedear()));
        when(transactionServiceClient.retrieveHistoricalSummary(anyMap())).thenReturn(Map.of());

        // retrieve cedears insights
        var getResponse = given()
                .when()
                .get("/v1/insights/cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnNoContentWhenNoCedearsInsights() {
        var getResponse = given()
                .when()
                .get("/v1/insights/cedears")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
    }

    @Test
    void shouldDefaultCedearChangeOrderingToUsdAndDeduplicateTickers() {
        givenCedearChangesWithCurrencyDependentOrder();

        var expectedJson = """
                [
                  {
                    "id": "AAPL",
                    "percentageChange24h": {
                      "ars": 1.0,
                      "usd": 5.0
                    },
                    "currentPrice": {
                      "ars": "158000",
                      "usd": "131.6"
                    }
                  },
                  {
                    "id": "SPY",
                    "percentageChange24h": {
                      "ars": 5.0,
                      "usd": 1.0
                    },
                    "currentPrice": {
                      "ars": "50000",
                      "usd": "33"
                    }
                  }
                ]
                """;

        var usdResponse = given()
                .when()
                .get("/v1/insights/cedears/change")
                .then()
                .extract()
                .response();

        assertEquals(200, usdResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(usdResponse.asString()));
    }

    @Test
    void shouldSortCedearChangesByArsWhenRequested() {
        givenCedearChangesWithCurrencyDependentOrder();

        var expectedJson = """
                [
                  {
                    "id": "SPY",
                    "percentageChange24h": {
                      "ars": 5.0,
                      "usd": 1.0
                    },
                    "currentPrice": {
                      "ars": "50000",
                      "usd": "33"
                    }
                  },
                  {
                    "id": "AAPL",
                    "percentageChange24h": {
                      "ars": 1.0,
                      "usd": 5.0
                    },
                    "currentPrice": {
                      "ars": "158000",
                      "usd": "131.6"
                    }
                  }
                ]
                """;

        var response = given()
                .queryParam("currency", "ARS")
                .when()
                .get("/v1/insights/cedears/change")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    void shouldReturnNoContentWhenNoCedearChanges() {
        var response = given()
                .when()
                .get("/v1/insights/cedears/change")
                .then()
                .extract()
                .response();

        assertEquals(204, response.statusCode());
    }

    @Test
    void shouldReturnOkWithTotalBalance() {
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
                  "balance": {
                    "ars": "1000000",
                    "usd": "660"
                  },
                  "netChange24h": {
                    "ars": "1000000",
                    "usd": "660"
                  },
                  "percentChange24h": {
                    "ars": 100.0,
                    "usd": 100.0
                  }
                }
                """;

        var response = given()
                .when()
                .get("/v1/insights/balance")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    void shouldReturnOkWithZeroTotalBalanceWhenNoCedears() {
        // no cedears in DB → service returns BalanceSummaryResponse.zero()
        var expectedJson = """
                {
                  "balance": {
                    "ars": "0",
                    "usd": "0"
                  },
                  "netChange24h": {
                    "ars": "0",
                    "usd": "0"
                  },
                  "percentChange24h": {
                    "ars": 0.0,
                    "usd": 0.0
                  }
                }
                """;

        var response = given()
                .when()
                .get("/v1/insights/balance")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    void shouldReturnOkWithTop24hGainer() {
        // seed broker and cedear
        QuarkusTransaction.requiringNew().run(() -> {
            var broker = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(broker);
            var cedear = new CedearEntity(CEDEAR_ID, "SPY", 20L, broker);
            cedearRepository.persist(cedear);
        });

        var topGainer = new CedearTopGainerResponse(
                new CedearSummaryResponse("SPY", new BigDecimal("50000"), new BigDecimal("1.25"), new BigDecimal("625")),
                new CedearSummaryResponse("AAPL", new BigDecimal("33"), new BigDecimal("0.75"), new BigDecimal("0.25"))
        );
        when(cedearsServiceClient.findTop24hGainer(anyList())).thenReturn(topGainer);

        var expectedJson = """
                {
                  "arsGainer": {
                    "ticker": "SPY",
                    "price": "50000",
                    "percentageLastDayChange": 1.25,
                    "netLastDayChange": "625"
                  },
                  "usdGainer": {
                    "ticker": "AAPL",
                    "price": "33",
                    "percentageLastDayChange": 0.75,
                    "netLastDayChange": "0.25"
                  }
                }
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/gainer")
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
                .get("/v1/insights/gainer")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
    }

    @Test
    void shouldReturnOkWithTopCedearsInArsAndUsd() {
        var aaplId = UUID.fromString("aaaaaaaa-0000-4000-8000-000000000001");
        QuarkusTransaction.requiringNew().run(() -> {
            var broker = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(broker);
            var spy = new CedearEntity(CEDEAR_ID, "SPY", 20L, broker);
            cedearRepository.persist(spy);
            var aapl = new CedearEntity(aaplId, "AAPL", 5L, broker);
            cedearRepository.persist(aapl);
        });

        // ARS: SPY=50000*20=1000000, AAPL=20000*5=100000 → total=1100000
        when(cedearsServiceClient.retrieveCedearPrices(anyCollection())).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14"))
        ));

        var expectedJson = """
                {
                  "ars": [
                    {
                      "ticker": "SPY",
                      "balance": "1000000",
                      "percentage": 90.91
                    },
                    {
                      "ticker": "AAPL",
                      "balance": "100000",
                      "percentage": 9.09
                    }
                  ],
                  "usd": [
                    {
                      "ticker": "SPY",
                      "balance": "660",
                      "percentage": 90.41
                    },
                    {
                      "ticker": "AAPL",
                      "balance": "70",
                      "percentage": 9.59
                    }
                  ]
                }
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithTopCedearsWithDifferentCurrencyRankings() {
        // USD: SPY=33*1=33, AAPL=100*5=500 → total=533 → AAPL ranks first
        var aaplId = UUID.fromString("aaaaaaaa-0000-4000-8000-000000000002");
        QuarkusTransaction.requiringNew().run(() -> {
            var broker = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(broker);
            var spy = new CedearEntity(CEDEAR_ID, "SPY", 1L, broker);
            cedearRepository.persist(spy);
            var aapl = new CedearEntity(aaplId, "AAPL", 5L, broker);
            cedearRepository.persist(aapl);
        });

        when(cedearsServiceClient.retrieveCedearPrices(anyCollection())).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("100"))
        ));

        var expectedJson = """
                {
                  "ars": [
                    {
                      "ticker": "AAPL",
                      "balance": "100000",
                      "percentage": 66.67
                    },
                    {
                      "ticker": "SPY",
                      "balance": "50000",
                      "percentage": 33.33
                    }
                  ],
                  "usd": [
                    {
                      "ticker": "AAPL",
                      "balance": "500",
                      "percentage": 93.81
                    },
                    {
                      "ticker": "SPY",
                      "balance": "33",
                      "percentage": 6.19
                    }
                  ]
                }
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnTenCedearsWithNoOthersWhenExactlyTenOwned() {
        // T01 has highest ARS price (10000), T10 has lowest (1000), total = 55000
        var tickers = List.of("T01", "T02", "T03", "T04", "T05", "T06", "T07", "T08", "T09", "T10");
        seedCedears(tickers);
        when(cedearsServiceClient.retrieveCedearPrices(anyCollection()))
                .thenReturn(buildDescendingArsPrices(tickers));

        var expectedJson = """
                [
                  {
                    "ticker": "T01",
                    "balance": "10000",
                    "percentage": 18.18
                  },
                  {
                    "ticker": "T02",
                    "balance": "9000",
                    "percentage": 16.36
                  },
                  {
                    "ticker": "T03",
                    "balance": "8000",
                    "percentage": 14.55
                  },
                  {
                    "ticker": "T04",
                    "balance": "7000",
                    "percentage": 12.73
                  },
                  {
                    "ticker": "T05",
                    "balance": "6000",
                    "percentage": 10.91
                  },
                  {
                    "ticker": "T06",
                    "balance": "5000",
                    "percentage": 9.09
                  },
                  {
                    "ticker": "T07",
                    "balance": "4000",
                    "percentage": 7.27
                  },
                  {
                    "ticker": "T08",
                    "balance": "3000",
                    "percentage": 5.45
                  },
                  {
                    "ticker": "T09",
                    "balance": "2000",
                    "percentage": 3.64
                  },
                  {
                    "ticker": "T10",
                    "balance": "1000",
                    "percentage": 1.82
                  }
                ]
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        var actualJson = objectMapper.readTree(getResponse.asString());
        assertEquals(objectMapper.readTree(expectedJson), actualJson.get("ars"));
        assertEquals(10, actualJson.get("usd").size());
        assertTrue(actualJson.get("usd").findValuesAsString("ticker").contains("T01"));
    }

    @Test
    void shouldReturnElevenElementsWithOthersWhenMoreThanTenOwned() {
        // T01 has highest ARS price (11000), T11 has lowest (1000), total = 66000
        // Top 10: T01–T10; Others: T11 (balance=1000.00, percentage=1.52)
        var tickers = List.of("T01", "T02", "T03", "T04", "T05", "T06", "T07", "T08", "T09", "T10", "T11");
        seedCedears(tickers);
        when(cedearsServiceClient.retrieveCedearPrices(anyCollection()))
                .thenReturn(buildDescendingArsPrices(tickers));

        var expectedJson = """
                [
                  {
                    "ticker": "T01",
                    "balance": "11000",
                    "percentage": 16.67
                  },
                  {
                    "ticker": "T02",
                    "balance": "10000",
                    "percentage": 15.15
                  },
                  {
                    "ticker": "T03",
                    "balance": "9000",
                    "percentage": 13.64
                  },
                  {
                    "ticker": "T04",
                    "balance": "8000",
                    "percentage": 12.12
                  },
                  {
                    "ticker": "T05",
                    "balance": "7000",
                    "percentage": 10.61
                  },
                  {
                    "ticker": "T06",
                    "balance": "6000",
                    "percentage": 9.09
                  },
                  {
                    "ticker": "T07",
                    "balance": "5000",
                    "percentage": 7.58
                  },
                  {
                    "ticker": "T08",
                    "balance": "4000",
                    "percentage": 6.06
                  },
                  {
                    "ticker": "T09",
                    "balance": "3000",
                    "percentage": 4.55
                  },
                  {
                    "ticker": "T10",
                    "balance": "2000",
                    "percentage": 3.03
                  },
                  {
                    "ticker": "Others",
                    "balance": "1000",
                    "percentage": 1.52
                  }
                ]
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        var actualJson = objectMapper.readTree(getResponse.asString());
        assertEquals(objectMapper.readTree(expectedJson), actualJson.get("ars"));
        assertEquals(11, actualJson.get("usd").size());
        assertEquals("Others", actualJson.get("usd").get(10).get("ticker").asString());
    }

    @Test
    void shouldReturnNoContentWhenNoCedearsForTopCedears() {
        var getResponse = given()
                .when()
                .get("/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
    }

    @Test
    void shouldReturnOkWithBrokerDistributionInBothCurrencies() {
        var iolId = UUID.fromString("bbbbbbbb-0000-4000-8000-000000000001");
        QuarkusTransaction.requiringNew().run(() -> {
            var balanz = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(balanz);
            var iol = new BrokerEntity(iolId, "IOL");
            brokerRepository.persist(iol);
            cedearRepository.persist(new CedearEntity(CEDEAR_ID, "SPY", 20L, balanz));
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "AAPL", 5L, balanz));
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "QQQ", 10L, iol));
        });

        when(cedearsServiceClient.retrieveCedearPrices(anyCollection())).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14")),
                "QQQ", new CedearPriceResponse(new BigDecimal("40000"), new BigDecimal("25"))
        ));

        var expectedJson = """
                [
                  {
                    "name": "Balanz",
                    "balance": {
                      "ars": "1100000",
                      "usd": "730"
                    },
                    "percentage": {
                      "ars": 73.33,
                      "usd": 74.49
                    }
                  },
                  {
                    "name": "IOL",
                    "balance": {
                      "ars": "400000",
                      "usd": "250"
                    },
                    "percentage": {
                      "ars": 26.67,
                      "usd": 25.51
                    }
                  }
                ]
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/brokers")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithBrokerDistributionInBothCurrenciesForAnotherPortfolio() {
        var iolId = UUID.fromString("bbbbbbbb-0000-4000-8000-000000000002");
        QuarkusTransaction.requiringNew().run(() -> {
            var balanz = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(balanz);
            var iol = new BrokerEntity(iolId, "IOL");
            brokerRepository.persist(iol);
            cedearRepository.persist(new CedearEntity(CEDEAR_ID, "SPY", 20L, balanz));
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "AAPL", 5L, balanz));
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "QQQ", 10L, iol));
        });

        when(cedearsServiceClient.retrieveCedearPrices(anyCollection())).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("50000"), new BigDecimal("33")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14")),
                "QQQ", new CedearPriceResponse(new BigDecimal("40000"), new BigDecimal("25"))
        ));

        var expectedJson = """
                [
                  {
                    "name": "Balanz",
                    "balance": {
                      "ars": "1100000",
                      "usd": "730"
                    },
                    "percentage": {
                      "ars": 73.33,
                      "usd": 74.49
                    }
                  },
                  {
                    "name": "IOL",
                    "balance": {
                      "ars": "400000",
                      "usd": "250"
                    },
                    "percentage": {
                      "ars": 26.67,
                      "usd": 25.51
                    }
                  }
                ]
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/brokers")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnNoContentWhenNoCedearsForBrokerDistribution() {
        var getResponse = given()
                .when()
                .get("/v1/insights/brokers")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
    }

    @Test
    void shouldReturnBrokerPortfolioInsightsWithBalancesAndAllocations() {
        var iolId = UUID.fromString("bbbbbbbb-0000-4000-8000-000000000003");
        QuarkusTransaction.requiringNew().run(() -> {
            var balanz = new BrokerEntity(BROKER_ID, "Balanz");
            var iol = new BrokerEntity(iolId, "IOL");
            brokerRepository.persist(balanz);
            brokerRepository.persist(iol);
            cedearRepository.persist(new CedearEntity(CEDEAR_ID, "SPY", 20L, balanz));
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "QQQ", 5L, balanz));
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "AAPL", 10L, iol));
        });

        when(cedearsServiceClient.retrieveCedearPrices(anyCollection())).thenReturn(Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("75000"), new BigDecimal("62.50")),
                "QQQ", new CedearPriceResponse(new BigDecimal("158000"), new BigDecimal("131.60")),
                "AAPL", new CedearPriceResponse(new BigDecimal("20000"), new BigDecimal("14"))
        ));

        var expectedJson = """
                {
                  "broker": {
                    "id": "b1767d88-1f8f-4245-87fc-ac10cb2ffb6c",
                    "name": "Balanz"
                  },
                  "balance": {
                    "ars": "2290000",
                    "usd": "1908"
                  },
                  "cedears": [
                    {
                      "ticker": "SPY",
                      "quantity": 20,
                      "balance": {
                        "ars": "1500000",
                        "usd": "1250"
                      },
                      "percentageAllocation": {
                        "ars": 65.5,
                        "usd": 65.51
                      }
                    },
                    {
                      "ticker": "QQQ",
                      "quantity": 5,
                      "balance": {
                        "ars": "790000",
                        "usd": "658"
                      },
                      "percentageAllocation": {
                        "ars": 34.5,
                        "usd": 34.49
                      }
                    }
                  ]
                }
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnNoContentWhenBrokerExistsWithoutCedears() {
        QuarkusTransaction.requiringNew().run(() -> brokerRepository.persist(new BrokerEntity(BROKER_ID, "Balanz")));

        var getResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
    }

    @Test
    void shouldReturnNotFoundWhenBrokerDoesNotExist() {
        var getResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(404, getResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, getResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(getResponse.asString()).get("type").asString());
        assertEquals("Broker with id '" + BROKER_ID + "' not found", getResponse.jsonPath().getString("errors[0]"));
    }

    @Test
    void shouldReturnBadRequestWhenBrokerIdIsNotAUuid() {
        var getResponse = given()
                .when()
                .get("/v1/insights/brokers/not-a-uuid")
                .then()
                .extract()
                .response();

        assertEquals(400, getResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, getResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(getResponse.asString()).get("type").asString());
    }

    @Test
    void shouldInvalidateCachedBrokerPortfolioAfterTransaction() {
        QuarkusTransaction.requiringNew().run(() -> brokerRepository.persist(new BrokerEntity(BROKER_ID, "Balanz")));

        var noHoldingsResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(204, noHoldingsResponse.statusCode());

        QuarkusTransaction.requiringNew().run(() -> {
            var broker = brokerRepository.findById(BROKER_ID);
            cedearRepository.persist(new CedearEntity(CEDEAR_ID, "SPY", 2L, broker));
        });

        var cachedNoHoldingsResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(204, cachedNoHoldingsResponse.statusCode());

        when(cedearsServiceClient.retrieveCedearPrices(anyCollection()))
                .thenReturn(Map.of("SPY", new CedearPriceResponse(new BigDecimal("100"), new BigDecimal("1"))));

        cacheService.evictCachesOnCedearTransaction("SPY");

        var firstHoldingsResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(200, firstHoldingsResponse.statusCode());
        assertEquals("200", firstHoldingsResponse.jsonPath().getString("balance.ars"));

        QuarkusTransaction.requiringNew().run(() -> {
            var holding = cedearRepository.findById(CEDEAR_ID);
            holding.setQuantity(3L);
        });

        var cachedHoldingsResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(200, cachedHoldingsResponse.statusCode());
        assertEquals("200", cachedHoldingsResponse.jsonPath().getString("balance.ars"));

        cacheService.evictCachesOnCedearTransaction("SPY");

        var updatedHoldingsResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(200, updatedHoldingsResponse.statusCode());
        assertEquals("300", updatedHoldingsResponse.jsonPath().getString("balance.ars"));
    }

    @Test
    void shouldInvalidateCachedBrokerPortfolioWhenBrokerChanges() {
        QuarkusTransaction.requiringNew().run(() -> brokerRepository.persist(new BrokerEntity(BROKER_ID, "Balanz")));

        var initialResponse = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(204, initialResponse.statusCode());

        QuarkusTransaction.requiringNew().run(() -> brokerRepository.deleteById(BROKER_ID));
        cacheService.evictBrokerCaches(BROKER_ID);

        var responseAfterDelete = given()
                .when()
                .get("/v1/insights/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(404, responseAfterDelete.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, responseAfterDelete.getContentType());
        assertEquals("about:blank", objectMapper.readTree(responseAfterDelete.asString()).get("type").asString());
    }

    @Test
    void shouldReturnOkWithCedearDetailsForSingleBroker() {
        QuarkusTransaction.requiringNew().run(() -> {
            var broker = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(broker);
            var cedear = new CedearEntity(CEDEAR_ID, "SPY", 20L, broker);
            cedearRepository.persist(cedear);
        });

        when(cedearsServiceClient.findByTicker("SPY")).thenReturn(cedear());

        var expectedJson = """
                {
                  "cedearInfo": {
                    "ticker": "SPY",
                    "name": "SPDR S&P 500 ETF Trust",
                    "ratio": 20,
                    "price": {
                      "ars": "50000",
                      "usd": "33"
                    },
                    "lastDayChange": {
                      "ars": 1.25,
                      "usd": 0.75
                    }
                  },
                  "balance": {
                    "ars": "1000000",
                    "usd": "660"
                  },
                  "brokers": [
                    {
                      "brokerId": "b1767d88-1f8f-4245-87fc-ac10cb2ffb6c",
                      "name": "Balanz",
                      "quantity": 20,
                      "balance": {
                        "ars": "1000000",
                        "usd": "660"
                      },
                      "percentage": 100.0
                    }
                  ]
                }
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/cedears/SPY")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithCedearDetailsForMultipleBrokers() {
        var broker2Id = UUID.fromString("b2767d88-1f8f-4245-87fc-ac10cb2ffb6c");
        var cedear2Id = UUID.fromString("2733baaf-f676-48b1-b7a0-5f6597e1ba7e");

        QuarkusTransaction.requiringNew().run(() -> {
            var broker1 = new BrokerEntity(BROKER_ID, "Balanz");
            var broker2 = new BrokerEntity(broker2Id, "IOL");
            brokerRepository.persist(broker1);
            brokerRepository.persist(broker2);
            cedearRepository.persist(new CedearEntity(CEDEAR_ID, "SPY", 10L, broker1));
            cedearRepository.persist(new CedearEntity(cedear2Id, "SPY", 10L, broker2));
        });

        when(cedearsServiceClient.findByTicker("SPY")).thenReturn(cedear());

        var expectedJson = """
                {
                  "cedearInfo": {
                    "ticker": "SPY",
                    "name": "SPDR S&P 500 ETF Trust",
                    "ratio": 20,
                    "price": {
                      "ars": "50000",
                      "usd": "33"
                    },
                    "lastDayChange": {
                      "ars": 1.25,
                      "usd": 0.75
                    }
                  },
                  "balance": {
                    "ars": "1000000",
                    "usd": "660"
                  },
                  "brokers": [
                    {
                      "brokerId": "b1767d88-1f8f-4245-87fc-ac10cb2ffb6c",
                      "name": "Balanz",
                      "quantity": 10,
                      "balance": {
                        "ars": "500000",
                        "usd": "330"
                      },
                      "percentage": 50.0
                    },
                    {
                      "brokerId": "b2767d88-1f8f-4245-87fc-ac10cb2ffb6c",
                      "name": "IOL",
                      "quantity": 10,
                      "balance": {
                        "ars": "500000",
                        "usd": "330"
                      },
                      "percentage": 50.0
                    }
                  ]
                }
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/cedears/SPY")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnNotFoundWhenCedearTickerDoesNotExist() {
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Not Found",
                  "status": 404,
                  "errors": ["Cedear 'XYZ' not found"],
                  "instance": "http://localhost:8081/v1/insights/cedears/XYZ"
                }
                """;

        var getResponse = given()
                .when()
                .get("/v1/insights/cedears/XYZ")
                .then()
                .extract()
                .response();

        assertEquals(404, getResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, getResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(getResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(DateRange.class)
    @DisplayName("Should return 204 when no historical data exists for historical balances")
    void shouldReturnNoHistoricalBalancesForAllDateRangesWhenNoData(DateRange dateRange) {
        var getResponse = given()
                .queryParam("dateRange", dateRange.name())
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
    }

    @Test
    @DisplayName("LAST_DAY: should return 200 with historical balances when data exists")
    void shouldReturnOkWithHistoricalBalancesForLastDay() {
        // LAST_DAY: days=1, targetPoints=2 → sample offsets: [0, 1]
        // 2 records: from and today
        var today = LocalDate.now(clock);
        var from = today.minusDays(1);

        QuarkusTransaction.requiringNew().run(() -> {
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1000.00"), new BigDecimal("10.00"), from));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1200.00"), new BigDecimal("12.00"), today));
        });

        var expectedJson = """
                {
                  "balances": [
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1000",
                        "usd": "10"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1200",
                        "usd": "12"
                      }
                    }
                  ],
                  "change": {
                    "arsChange": 20.0,
                    "usdChange": 20.0
                  },
                  "priceDifference": {
                    "arsDifference": "200",
                    "usdDifference": "2"
                  }
                }
                """.formatted(from, today);

        var response = given()
                .queryParam("dateRange", "LAST_DAY")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    @DisplayName("THREE_DAYS: should return 200 with historical balances when data exists")
    void shouldReturnOkWithHistoricalBalancesForThreeDays() {
        // THREE_DAYS: days=3, targetPoints=3 → sample offsets: [0, 2, 3]
        // 3 records: from, from+2, today
        var today = LocalDate.now(clock);
        var from = today.minusDays(3);
        var d1 = from.plusDays(2); // offset index 1: round(1 * 3 / 2) = 2

        QuarkusTransaction.requiringNew().run(() -> {
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("800.00"), new BigDecimal("8.00"), from));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1000.00"), new BigDecimal("10.00"), d1));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1200.00"), new BigDecimal("12.00"), today));
        });

        var expectedJson = """
                {
                  "balances": [
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "800",
                        "usd": "8"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1000",
                        "usd": "10"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1200",
                        "usd": "12"
                      }
                    }
                  ],
                  "change": {
                    "arsChange": 50.0,
                    "usdChange": 50.0
                  },
                  "priceDifference": {
                    "arsDifference": "400",
                    "usdDifference": "4"
                  }
                }
                """.formatted(from, d1, today);

        var response = given()
                .queryParam("dateRange", "THREE_DAYS")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    @DisplayName("ONE_WEEK: should return 200 with historical balances when data exists")
    void shouldReturnOkWithHistoricalBalancesForOneWeek() {
        // ONE_WEEK: days=7, targetPoints=7 → sample offsets: [0, 1, 2, 4, 5, 6, 7]
        // 4 records: from, from+2, from+5, today
        var today = LocalDate.now(clock);
        var from = today.minusDays(7);
        var d1 = from.plusDays(2); // offset index 2: round(2 * 7 / 6) = 2
        var d2 = from.plusDays(5); // offset index 4: round(4 * 7 / 6) = 5

        QuarkusTransaction.requiringNew().run(() -> {
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("600.00"), new BigDecimal("6.00"), from));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("800.00"), new BigDecimal("8.00"), d1));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1000.00"), new BigDecimal("10.00"), d2));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1200.00"), new BigDecimal("12.00"), today));
        });

        var expectedJson = """
                {
                  "balances": [
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "600",
                        "usd": "6"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "800",
                        "usd": "8"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1000",
                        "usd": "10"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1200",
                        "usd": "12"
                      }
                    }
                  ],
                  "change": {
                    "arsChange": 100.0,
                    "usdChange": 100.0
                  },
                  "priceDifference": {
                    "arsDifference": "600",
                    "usdDifference": "6"
                  }
                }
                """.formatted(from, d1, d2, today);

        var response = given()
                .queryParam("dateRange", "ONE_WEEK")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    @DisplayName("ONE_MONTH: should return 200 with historical balances when data exists")
    void shouldReturnOkWithHistoricalBalancesForOneMonth() {
        // ONE_MONTH: days=30, targetPoints=10 → sample offsets: [0, 3, 7, 10, 13, 17, 20, 23, 27, 30]
        // 5 records: from, from+7, from+13, from+23, today
        var today = LocalDate.now(clock);
        var from = today.minusDays(30);
        var d1 = from.plusDays(7);  // offset index 2: round(2 * 30 / 9) = 7
        var d2 = from.plusDays(13); // offset index 4: round(4 * 30 / 9) = 13
        var d3 = from.plusDays(23); // offset index 7: round(7 * 30 / 9) = 23

        QuarkusTransaction.requiringNew().run(() -> {
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("500.00"), new BigDecimal("5.00"), from));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("700.00"), new BigDecimal("7.00"), d1));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("900.00"), new BigDecimal("9.00"), d2));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1100.00"), new BigDecimal("11.00"), d3));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1500.00"), new BigDecimal("15.00"), today));
        });

        var expectedJson = """
                {
                  "balances": [
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "500",
                        "usd": "5"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "700",
                        "usd": "7"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "900",
                        "usd": "9"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1100",
                        "usd": "11"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1500",
                        "usd": "15"
                      }
                    }
                  ],
                  "change": {
                    "arsChange": 200.0,
                    "usdChange": 200.0
                  },
                  "priceDifference": {
                    "arsDifference": "1000",
                    "usdDifference": "10"
                  }
                }
                """.formatted(from, d1, d2, d3, today);

        var response = given()
                .queryParam("dateRange", "ONE_MONTH")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    @DisplayName("THREE_MONTHS: should return 200 with historical balances when data exists")
    void shouldReturnOkWithHistoricalBalancesForThreeMonths() {
        // THREE_MONTHS: days=90, targetPoints=12 → sample offsets: [0, 8, 16, 25, 33, 41, 49, 57, 65, 74, 82, 90]
        // 6 records: from, from+16, from+33, from+57, from+82, today
        var today = LocalDate.now(clock);
        var from = today.minusDays(90);
        var d1 = from.plusDays(16); // offset index 2:  round(2 * 90 / 11) = 16
        var d2 = from.plusDays(33); // offset index 4:  round(4 * 90 / 11) = 33
        var d3 = from.plusDays(57); // offset index 7:  round(7 * 90 / 11) = 57
        var d4 = from.plusDays(82); // offset index 10: round(10 * 90 / 11) = 82

        QuarkusTransaction.requiringNew().run(() -> {
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("400.00"), new BigDecimal("4.00"), from));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("600.00"), new BigDecimal("6.00"), d1));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("800.00"), new BigDecimal("8.00"), d2));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1000.00"), new BigDecimal("10.00"), d3));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1200.00"), new BigDecimal("12.00"), d4));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1600.00"), new BigDecimal("16.00"), today));
        });

        var expectedJson = """
                {
                  "balances": [
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "400",
                        "usd": "4"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "600",
                        "usd": "6"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "800",
                        "usd": "8"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1000",
                        "usd": "10"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1200",
                        "usd": "12"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1600",
                        "usd": "16"
                      }
                    }
                  ],
                  "change": {
                    "arsChange": 300.0,
                    "usdChange": 300.0
                  },
                  "priceDifference": {
                    "arsDifference": "1200",
                    "usdDifference": "12"
                  }
                }
                """.formatted(from, d1, d2, d3, d4, today);

        var response = given()
                .queryParam("dateRange", "THREE_MONTHS")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    @DisplayName("SIX_MONTHS: should return 200 with historical balances when data exists")
    void shouldReturnOkWithHistoricalBalancesForSixMonths() {
        // SIX_MONTHS: days=180, targetPoints=15 → sample offsets: [0, 13, 26, 39, 51, 64, 77, 90, 103, 116, 129, 141, 154, 167, 180]
        // 7 records: from, from+26, from+51, from+90, from+129, from+167, today
        var today = LocalDate.now(clock);
        var from = today.minusDays(180);
        var d1 = from.plusDays(26);  // offset index 2:  round(2 * 180 / 14) = 26
        var d2 = from.plusDays(51);  // offset index 4:  round(4 * 180 / 14) = 51
        var d3 = from.plusDays(90);  // offset index 7:  round(7 * 180 / 14) = 90
        var d4 = from.plusDays(129); // offset index 10: round(10 * 180 / 14) = 129
        var d5 = from.plusDays(167); // offset index 13: round(13 * 180 / 14) = 167

        QuarkusTransaction.requiringNew().run(() -> {
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("300.00"), new BigDecimal("3.00"), from));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("500.00"), new BigDecimal("5.00"), d1));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("700.00"), new BigDecimal("7.00"), d2));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("900.00"), new BigDecimal("9.00"), d3));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1100.00"), new BigDecimal("11.00"), d4));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1300.00"), new BigDecimal("13.00"), d5));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1800.00"), new BigDecimal("18.00"), today));
        });

        var expectedJson = """
                {
                  "balances": [
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "300",
                        "usd": "3"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "500",
                        "usd": "5"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "700",
                        "usd": "7"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "900",
                        "usd": "9"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1100",
                        "usd": "11"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1300",
                        "usd": "13"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1800",
                        "usd": "18"
                      }
                    }
                  ],
                  "change": {
                    "arsChange": 500.0,
                    "usdChange": 500.0
                  },
                  "priceDifference": {
                    "arsDifference": "1500",
                    "usdDifference": "15"
                  }
                }
                """.formatted(from, d1, d2, d3, d4, d5, today);

        var response = given()
                .queryParam("dateRange", "SIX_MONTHS")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    @DisplayName("ONE_YEAR: should return 200 with historical balances when data exists")
    void shouldReturnOkWithHistoricalBalancesForOneYear() {
        // ONE_YEAR: days=365, targetPoints=20 → sample offsets: [0, 19, 38, 58, 77, 96, 115, 134, 154, 173, 192, 211, 231, 250, 269, 288, 307, 327, 346, 365]
        // 8 records: from, from+38, from+77, from+134, from+192, from+250, from+327, today
        var today = LocalDate.now(clock);
        var from = today.minusDays(365);
        var d1 = from.plusDays(38);  // offset index 2:  round(2 * 365 / 19) = 38
        var d2 = from.plusDays(77);  // offset index 4:  round(4 * 365 / 19) = 77
        var d3 = from.plusDays(134); // offset index 7:  round(7 * 365 / 19) = 134
        var d4 = from.plusDays(192); // offset index 10: round(10 * 365 / 19) = 192
        var d5 = from.plusDays(250); // offset index 13: round(13 * 365 / 19) = 250
        var d6 = from.plusDays(327); // offset index 17: round(17 * 365 / 19) = 327

        QuarkusTransaction.requiringNew().run(() -> {
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("200.00"), new BigDecimal("2.00"), from));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("400.00"), new BigDecimal("4.00"), d1));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("600.00"), new BigDecimal("6.00"), d2));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("800.00"), new BigDecimal("8.00"), d3));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1000.00"), new BigDecimal("10.00"), d4));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1200.00"), new BigDecimal("12.00"), d5));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1400.00"), new BigDecimal("14.00"), d6));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1800.00"), new BigDecimal("18.00"), today));
        });

        var expectedJson = """
                {
                  "balances": [
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "200",
                        "usd": "2"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "400",
                        "usd": "4"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "600",
                        "usd": "6"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "800",
                        "usd": "8"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1000",
                        "usd": "10"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1200",
                        "usd": "12"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1400",
                        "usd": "14"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1800",
                        "usd": "18"
                      }
                    }
                  ],
                  "change": {
                    "arsChange": 800.0,
                    "usdChange": 800.0
                  },
                  "priceDifference": {
                    "arsDifference": "1600",
                    "usdDifference": "16"
                  }
                }
                """.formatted(from, d1, d2, d3, d4, d5, d6, today);

        var response = given()
                .queryParam("dateRange", "ONE_YEAR")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenDateRangeIsInvalid() {
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "Invalid request parameter",
                  "errors": ["Invalid value 'FOUR_MONTHS'. Allowed values: [LAST_DAY, THREE_DAYS, ONE_WEEK, ONE_MONTH, THREE_MONTHS, SIX_MONTHS, ONE_YEAR, ALL]"],
                  "instance": "http://localhost:8081/v1/insights/balances/history"
                }
                """;

        var getResponse = given()
                .queryParam("dateRange", "FOUR_MONTHS")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(400, getResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, getResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(getResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    @DisplayName("ALL: should return 200 with historical balances spanning all stored history")
    void shouldReturnOkWithHistoricalBalancesForAll() {
        // ALL: targetPoints=20, from=today-100, to=today
        // totalDays=100, points=20 → sample offsets: [0, 5, 11, 16, 21, 26, 32, 37, 42, 47, 53, 58, 63, 68, 74, 79, 84, 89, 95, 100]
        // 8 records seeded on indices 0, 2, 5, 7, 10, 13, 16, 19 (offsets 0, 11, 26, 37, 53, 68, 84, 100)
        var today = LocalDate.now(clock);
        var from = today.minusDays(100);
        var d1 = from.plusDays(11);  // offset index 2:  round(2  * 100 / 19) = 11
        var d2 = from.plusDays(26);  // offset index 5:  round(5  * 100 / 19) = 26
        var d3 = from.plusDays(37);  // offset index 7:  round(7  * 100 / 19) = 37
        var d4 = from.plusDays(53);  // offset index 10: round(10 * 100 / 19) = 53
        var d5 = from.plusDays(68);  // offset index 13: round(13 * 100 / 19) = 68
        var d6 = from.plusDays(84);  // offset index 16: round(16 * 100 / 19) = 84

        QuarkusTransaction.requiringNew().run(() -> {
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("200.00"),  new BigDecimal("2.00"),  from));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("400.00"),  new BigDecimal("4.00"),  d1));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("600.00"),  new BigDecimal("6.00"),  d2));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("800.00"),  new BigDecimal("8.00"),  d3));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1000.00"), new BigDecimal("10.00"), d4));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1200.00"), new BigDecimal("12.00"), d5));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1400.00"), new BigDecimal("14.00"), d6));
            dateBalanceRepository.persist(new DateBalanceEntity(new BigDecimal("1800.00"), new BigDecimal("18.00"), today));
        });

        // arsChange = (1800 - 200) / 200 * 100 = 800.0
        // arsDiff = 1600.00 | usdDiff = 16.00
        var expectedJson = """
                {
                  "balances": [
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "200",
                        "usd": "2"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "400",
                        "usd": "4"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "600",
                        "usd": "6"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "800",
                        "usd": "8"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1000",
                        "usd": "10"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1200",
                        "usd": "12"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1400",
                        "usd": "14"
                      }
                    },
                    {
                      "date": "%s",
                      "balance": {
                        "ars": "1800",
                        "usd": "18"
                      }
                    }
                  ],
                  "change": {
                    "arsChange": 800.0,
                    "usdChange": 800.0
                  },
                  "priceDifference": {
                    "arsDifference": "1600",
                    "usdDifference": "16"
                  }
                }
                """.formatted(from, d1, d2, d3, d4, d5, d6, today);

        var response = given()
                .queryParam("dateRange", "ALL")
                .when()
                .get("/v1/insights/balances/history")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
    }

    private void assertStringSchema(JsonNode schema) {
        var type = schema.get("type");
        assertTrue(
                type != null && (type.isString() && "string".equals(type.stringValue())
                        || type.isArray() && type.toString().contains("\"string\"")),
                () -> "Expected string schema, got: " + schema
        );
    }

    private void seedCedears(List<String> tickers) {
        QuarkusTransaction.requiringNew().run(() -> {
            var broker = new BrokerEntity(BROKER_ID, "Balanz");
            brokerRepository.persist(broker);

            tickers.forEach(ticker -> cedearRepository.persist(
                    new CedearEntity(UUID.randomUUID(), ticker, 1L, broker)
            ));
        });
    }

    private void givenCedearChangesWithCurrencyDependentOrder() {
        QuarkusTransaction.requiringNew().run(() -> {
            var balanz = new BrokerEntity(UUID.randomUUID(), "Balanz");
            var iol = new BrokerEntity(UUID.randomUUID(), "IOL");
            brokerRepository.persist(balanz);
            brokerRepository.persist(iol);
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "SPY", 20L, balanz));
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "SPY", 10L, iol));
            cedearRepository.persist(new CedearEntity(UUID.randomUUID(), "AAPL", 5L, balanz));
        });

        var date = LocalDateTime.of(2025, Month.SEPTEMBER, 26, 16, 0);
        var spyResponse = new CedearClientResponse(
                "SPY",
                "SPDR S&P 500 ETF Trust",
                new Price(new BigDecimal("50000"), new BigDecimal("33")),
                new LastDayChange(new BigDecimal("5.0"), new BigDecimal("1.0")),
                20L,
                "RAVA",
                date
        );
        var aaplResponse = new CedearClientResponse(
                "AAPL",
                "Apple Inc.",
                new Price(new BigDecimal("158000"), new BigDecimal("131.60")),
                new LastDayChange(new BigDecimal("1.0"), new BigDecimal("5.0")),
                20L,
                "RAVA",
                date
        );

        when(cedearsServiceClient.findAllByTickers(anyCollection())).thenReturn(List.of(spyResponse, aaplResponse));
    }

    /**
     * Assigns descending ARS prices so that tickers.get(0) has the highest balance
     * and tickers.get(n-1) has the lowest. Each cedear has qty=1, so:
     * price(i) = (tickers.size() - i) * 1000
     */
    private Map<String, CedearPriceResponse> buildDescendingArsPrices(List<String> tickers) {
        var prices = new HashMap<String, CedearPriceResponse>();

        for (int i = 0; i < tickers.size(); i++) {
            prices.put(tickers.get(i), new CedearPriceResponse(
                    new BigDecimal((tickers.size() - i) * 1000), BigDecimal.ONE
            ));
        }

        return prices;
    }
}
