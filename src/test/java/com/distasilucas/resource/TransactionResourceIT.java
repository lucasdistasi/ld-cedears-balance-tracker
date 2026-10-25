package com.distasilucas.resource;

import com.distasilucas.AbstractRedisIntegrationTest;
import com.distasilucas.config.PostgresTestProfile;
import com.distasilucas.config.PostgresTestResource;
import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.repository.BrokerRepository;
import com.distasilucas.repository.CedearRepository;
import com.distasilucas.service.external.ArsDollarServiceClient;
import com.distasilucas.service.external.CedearsServiceClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.cache.CacheManager;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static com.distasilucas.service.TestUtils.cedear;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestProfile(PostgresTestProfile.class)
@QuarkusTestResource(value = PostgresTestResource.class, restrictToAnnotatedClass = true)
class TransactionResourceIT extends AbstractRedisIntegrationTest {

    @Inject
    BrokerRepository brokerRepository;

    @Inject
    CedearRepository cedearRepository;

    @Inject
    CacheManager cacheManager;

    @Inject
    ObjectMapper objectMapper;

    @InjectMock
    CedearsServiceClient cedearsServiceClient;

    @InjectMock
    ArsDollarServiceClient arsDollarServiceClient;

    private static final UUID BROKER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            cedearRepository.deleteAll();
            brokerRepository.deleteAll();
        });
        QuarkusTransaction.requiringNew().run(() -> brokerRepository.persist(new BrokerEntity(BROKER_ID, "Test Broker")));
        cacheManager.getCache("find-all-brokers-cache").orElseThrow().invalidateAll();

        when(cedearsServiceClient.findByTicker(any())).thenReturn(cedear());
        when(arsDollarServiceClient.findCclMidPriceByDate(any(LocalDate.class))).thenReturn(new BigDecimal("1450.00"));
    }

    private static final String TRANSACTIONS_PATH = "/v1/transactions";

    @Test
    void shouldReturnCreatedWhenTransactionIsValid() {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2026-01-01T10:00:00"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(201, postResponse.statusCode());
    }

    @Test
    void shouldReturnCreatedWhenTaxesIsNull() {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": null,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(201, postResponse.statusCode());
    }

    @Test
    void shouldReturnCreatedWhenTaxesIsNotPresent() {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(201, postResponse.statusCode());
    }

    @Test
    void shouldReturnBadRequestWhenTickerIsBlank() throws Exception {
        var requestBody = """
                {
                  "ticker": "",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Ticker cannot be blank",
                    "Ticker must contain between 1 and 12 characters",
                    "Ticker must contain only letters, numbers, dots or dashes"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenTickerHas13Characters() throws Exception {
        var requestBody = """
                {
                  "ticker": "ABCDEFGHIJKLM",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Ticker must contain between 1 and 12 characters"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenTickerDoesNotMatchPattern() throws Exception {
        var requestBody = """
                {
                  "ticker": "CEDEAR$#",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Ticker must contain only letters, numbers, dots or dashes"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenQuantityIsNull() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": null,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Quantity cannot be null"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void shouldReturnBadRequestWhenQuantityIsZeroOrNegative(long invalidQuantity) throws Exception {
        var requestBody = String.format("""
                {
                  "ticker": "SPY",
                  "quantity": %d,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """, invalidQuantity);
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Quantity must be a positive number"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenQuantityExceedsDigitsLimit() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 9999999999999,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Quantity must have at most 12 digits"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenQuantityExceedsLongMaxValue() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 99999999999999999999999999999999,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "The request could not be processed due to invalid data",
                  "errors": [
                    "Invalid value for field 'quantity'"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenSubtotalExceedsDigitsLimit() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 99999999999999.99,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Subtotal must have at most 12 integer digits and 2 fraction digits"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenTaxExceedsDigitsLimit() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 9999999999999.99
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Each tax value must have at most 12 integer digits and 2 fraction digits"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenTypeIsNull() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": null,
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Transaction type cannot be null"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenTypeIsInvalid() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "XYZ",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "One or more fields could not be deserialized due to invalid format or type",
                  "errors": [
                    "Invalid value for field 'type'. Allowed values: [BUY, SELL]"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenSubtotalIsNull() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": null,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Subtotal cannot be null"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 0.001, -5.0})
    void shouldReturnBadRequestWhenSubtotalIsTooLow(double invalidSubtotal) throws Exception {
        var requestBody = String.format("""
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": %.3f,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """, invalidSubtotal);
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Subtotal must be at least 0.01",
                    "Subtotal must have at most 12 integer digits and 2 fraction digits"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -2.5})
    void shouldReturnBadRequestWhenAnyTaxIsZeroOrNegative(double invalidTax) throws Exception {
        var requestBody = String.format("""
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "okTax": 1.25,
                    "badTax": %.2f
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """, invalidTax);
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "All tax values must be positive"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenBrokerIdIsNull() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": null,
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Broker ID cannot be null"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenBrokerIdIsNotPresent() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Broker ID cannot be null"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenBrokerIdIsInvalid() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "123",
                  "date": "2020-01-01T10:00:00"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "One or more fields could not be deserialized due to invalid format or type",
                  "errors": [
                    "Invalid value for field 'brokerId'"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenDateIsNull() throws Exception {
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": null
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Date cannot be null"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenDateIsInTheFuture() throws Exception {
        var futureDate = LocalDateTime.now().plusDays(1);
        var requestBody = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "taxes": {
                    "tax": 1.25
                  },
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "futureDate"
                }
                """.replace("futureDate", futureDate.toString());
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Date cannot be in the future"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnAllValidationMessagesWhenMultipleErrors() throws Exception {
        var futureDate = LocalDateTime.now().plusDays(1);
        var requestBody = """
                {
                  "ticker": "",
                  "quantity": -5,
                  "type": null,
                  "subtotal": 0.00,
                  "brokerId": null,
                  "date": "futureDate"
                }
                """.replace("futureDate", futureDate.toString());
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "Validation failed for request body, request parameters or path variables",
                  "errors": [
                    "Broker ID cannot be null",
                    "Date cannot be in the future",
                    "Quantity must be a positive number",
                    "Subtotal must be at least 0.01",
                    "Ticker cannot be blank",
                    "Ticker must contain between 1 and 12 characters",
                    "Ticker must contain only letters, numbers, dots or dashes",
                    "Transaction type cannot be null"
                  ],
                  "instance": "http://localhost:8081/v1/transactions"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asText());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }
}
