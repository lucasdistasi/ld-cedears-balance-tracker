package com.distasilucas.resource;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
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

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    void shouldReturnNoContentWhenNoCedearsInsights() {
        var getResponse = given()
                .when()
                .get("/api/v1/insights/cedears")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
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

    @Test
    void shouldReturnOkWithTopCedearsInArs() throws Exception {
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
                [
                  {
                    "ticker": "SPY",
                    "balance": "1000000.00",
                    "percentage": 90.91
                  },
                  {
                    "ticker": "AAPL",
                    "balance": "100000.00",
                    "percentage": 9.09
                  }
                ]
                """;

        var getResponse = given()
                .queryParam("currency", "ARS")
                .when()
                .get("/api/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithTopCedearsInUsd() throws Exception {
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
                [
                  {
                    "ticker": "AAPL",
                    "balance": "500.00",
                    "percentage": 93.81
                  },
                  {
                    "ticker": "SPY",
                    "balance": "33.00",
                    "percentage": 6.19
                  }
                ]
                """;

        var getResponse = given()
                .queryParam("currency", "USD")
                .when()
                .get("/api/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnTenCedearsWithNoOthersWhenExactlyTenOwned() throws Exception {
        // T01 has highest ARS price (10000), T10 has lowest (1000), total = 55000
        var tickers = List.of("T01", "T02", "T03", "T04", "T05", "T06", "T07", "T08", "T09", "T10");
        seedCedears(tickers);
        when(cedearsServiceClient.retrieveCedearPrices(anyCollection()))
                .thenReturn(buildDescendingArsPrices(tickers));

        var expectedJson = """
                [
                  { "ticker": "T01", "balance": "10000.00", "percentage": 18.18 },
                  { "ticker": "T02", "balance": "9000.00",  "percentage": 16.36 },
                  { "ticker": "T03", "balance": "8000.00",  "percentage": 14.55 },
                  { "ticker": "T04", "balance": "7000.00",  "percentage": 12.73 },
                  { "ticker": "T05", "balance": "6000.00",  "percentage": 10.91 },
                  { "ticker": "T06", "balance": "5000.00",  "percentage": 9.09  },
                  { "ticker": "T07", "balance": "4000.00",  "percentage": 7.27  },
                  { "ticker": "T08", "balance": "3000.00",  "percentage": 5.45  },
                  { "ticker": "T09", "balance": "2000.00",  "percentage": 3.64  },
                  { "ticker": "T10", "balance": "1000.00",  "percentage": 1.82  }
                ]
                """;

        var getResponse = given()
                .queryParam("currency", "ARS")
                .when()
                .get("/api/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnElevenElementsWithOthersWhenMoreThanTenOwned() throws Exception {
        // T01 has highest ARS price (11000), T11 has lowest (1000), total = 66000
        // Top 10: T01–T10; Others: T11 (balance=1000.00, percentage=1.52)
        var tickers = List.of("T01", "T02", "T03", "T04", "T05", "T06", "T07", "T08", "T09", "T10", "T11");
        seedCedears(tickers);
        when(cedearsServiceClient.retrieveCedearPrices(anyCollection()))
                .thenReturn(buildDescendingArsPrices(tickers));

        var expectedJson = """
                [
                  { "ticker": "T01",    "balance": "11000.00", "percentage": 16.67 },
                  { "ticker": "T02",    "balance": "10000.00", "percentage": 15.15 },
                  { "ticker": "T03",    "balance": "9000.00",  "percentage": 13.64 },
                  { "ticker": "T04",    "balance": "8000.00",  "percentage": 12.12 },
                  { "ticker": "T05",    "balance": "7000.00",  "percentage": 10.61 },
                  { "ticker": "T06",    "balance": "6000.00",  "percentage": 9.09  },
                  { "ticker": "T07",    "balance": "5000.00",  "percentage": 7.58  },
                  { "ticker": "T08",    "balance": "4000.00",  "percentage": 6.06  },
                  { "ticker": "T09",    "balance": "3000.00",  "percentage": 4.55  },
                  { "ticker": "T10",    "balance": "2000.00",  "percentage": 3.03  },
                  { "ticker": "Others", "balance": "1000.00",  "percentage": 1.52  }
                ]
                """;

        var getResponse = given()
                .queryParam("currency", "ARS")
                .when()
                .get("/api/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnNoContentWhenNoCedearsForTopCedears() {
        var getResponse = given()
                .queryParam("currency", "ARS")
                .when()
                .get("/api/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
    }

    @Test
    void shouldReturnBadRequestWhenCurrencyIsInvalid() throws Exception {
        var expectedJson = """
                {
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "Invalid request parameter",
                  "errors": ["Invalid currency value 'GBP'. Allowed values: [ARS, USD]"],
                  "instance": "http://localhost:8081/api/v1/insights/top-cedears"
                }
                """;

        var getResponse = given()
                .queryParam("currency", "GBP")
                .when()
                .get("/api/v1/insights/top-cedears")
                .then()
                .extract()
                .response();

        assertEquals(400, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithCedearDetailsForSingleBroker() throws Exception {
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
                    "ars": "1000000.00",
                    "usd": "660.00"
                  },
                  "brokers": [
                    {
                      "name": "Balanz",
                      "quantity": 20,
                      "balance": {
                        "ars": "1000000.00",
                        "usd": "660.00"
                      },
                      "percentage": 100.0
                    }
                  ]
                }
                """;

        var getResponse = given()
                .when()
                .get("/api/v1/insights/cedears/SPY")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithCedearDetailsForMultipleBrokers() throws Exception {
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
                    "ars": "1000000.00",
                    "usd": "660.00"
                  },
                  "brokers": [
                    {
                      "name": "Balanz",
                      "quantity": 10,
                      "balance": {
                        "ars": "500000.00",
                        "usd": "330.00"
                      },
                      "percentage": 50.0
                    },
                    {
                      "name": "IOL",
                      "quantity": 10,
                      "balance": {
                        "ars": "500000.00",
                        "usd": "330.00"
                      },
                      "percentage": 50.0
                    }
                  ]
                }
                """;

        var getResponse = given()
                .when()
                .get("/api/v1/insights/cedears/SPY")
                .then()
                .extract()
                .response();

        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnNotFoundWhenCedearTickerDoesNotExist() throws Exception {
        var expectedJson = """
                {
                  "title": "Not Found",
                  "status": 404,
                  "errors": ["Cedear with ticker [XYZ] not found"],
                  "instance": "http://localhost:8081/api/v1/insights/cedears/XYZ"
                }
                """;

        var getResponse = given()
                .when()
                .get("/api/v1/insights/cedears/XYZ")
                .then()
                .extract()
                .response();

        assertEquals(404, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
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
