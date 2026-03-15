package com.distasilucas.resource;

import com.distasilucas.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.Set;

import static com.distasilucas.constants.Constants.CONSTRAINT_VIOLATION_DETAIL;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

@TestProfile(NoInfraProfile.class)
@QuarkusTest
class TransactionResourceIT {

    @Inject
    ObjectMapper objectMapper;

    @InjectMock
    TransactionService transactionService;

    private static final String TRANSACTIONS_PATH = "/api/v1/transactions";
    private static final String INSTANCE = "http://localhost:8081/api/v1/transactions";

    @Test
    void shouldReturnCreatedWhenTransactionIsValid() {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(201, response.statusCode());
    }

    @Test
    void shouldReturnCreatedWhenTaxesIsNull() {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(201, response.statusCode());
    }

    @Test
    void shouldReturnCreatedWhenTaxesIsNotPresent() {
        var bodyRequest = """
                {
                  "ticker": "SPY",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        assertEquals(201, response.statusCode());
    }

    @Test
    void shouldReturnBadRequestWhenTickerIsBlank() throws Exception {
        var bodyRequest = """
                {
                  "ticker": "",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(3, error.get("errors").size());
        var actualErrors = Set.of(
            error.get("errors").get(0).asText(),
            error.get("errors").get(1).asText(),
            error.get("errors").get(2).asText()
        );
        var expectedErrors = Set.of(
            "Ticker cannot be blank",
            "Ticker must contain between 1 and 12 characters",
            "Ticker must contain only letters, numbers, dots or dashes"
        );
        assertEquals(expectedErrors, actualErrors);
    }

    @Test
    void shouldReturnBadRequestWhenTickerHas13Characters() throws Exception {
        var bodyRequest = """
                {
                  "ticker": "ABCDEFGHIJKLM",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Ticker must contain between 1 and 12 characters", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenTickerDoesNotMatchPattern() throws Exception {
        var bodyRequest = """
                {
                  "ticker": "CEDEAR$#",
                  "quantity": 10,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """;

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Ticker must contain only letters, numbers, dots or dashes", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenQuantityIsNull() throws Exception {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Quantity cannot be null", error.get("errors").get(0).asText());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void shouldReturnBadRequestWhenQuantityIsZeroOrNegative(long invalidQuantity) throws Exception {
        var bodyRequest = String.format("""
                {
                  "ticker": "SPY",
                  "quantity": %d,
                  "type": "BUY",
                  "subtotal": 100.00,
                  "brokerId": "00000000-0000-0000-0000-000000000001",
                  "date": "2020-01-01T10:00:00"
                }
                """, invalidQuantity);

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Quantity must be a positive number", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenTypeIsNull() throws Exception {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Transaction type cannot be null", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenTypeIsInvalid() throws Exception {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals("One or more fields could not be deserialized due to invalid format or type", error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Invalid value for field 'type'. Allowed values: [BUY, SELL]", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenSubtotalIsNull() throws Exception {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Subtotal cannot be null", error.get("errors").get(0).asText());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 0.001, -5.0})
    void shouldReturnBadRequestWhenSubtotalIsTooLow(double invalidSubtotal) throws Exception {
        var bodyRequest = String.format("""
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Subtotal must be at least 0.01", error.get("errors").get(0).asText());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -2.5})
    void shouldReturnBadRequestWhenAnyTaxIsZeroOrNegative(double invalidTax) throws Exception {
        var bodyRequest = String.format("""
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("All tax values must be positive", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenBrokerIdIsNull() throws Exception {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Broker ID cannot be null", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenBrokerIdIsNotPresent() throws Exception {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Broker ID cannot be null", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenBrokerIdIsInvalid() throws Exception {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals("One or more fields could not be deserialized due to invalid format or type", error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Invalid value for field 'brokerId'", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenDateIsNull() throws Exception {
        var bodyRequest = """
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

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Date cannot be null", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnBadRequestWhenDateIsInTheFuture() throws Exception {
        var today = LocalDateTime.now().plusDays(1);
        var bodyRequest = """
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
                """.replace("futureDate",  today.toString());

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();
        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Date cannot be in the future", error.get("errors").get(0).asText());
    }

    @Test
    void shouldReturnAllValidationMessagesWhenMultipleErrors() throws Exception {
        var futureDate = LocalDateTime.now().plusDays(1);
        var bodyRequest = """
                {
                  "ticker": "",
                  "quantity": -5,
                  "type": null,
                  "subtotal": 0.00,
                  "brokerId": null,
                  "date": "futureDate"
                }
                """.replace("futureDate",  futureDate.toString());

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post(TRANSACTIONS_PATH)
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals(INSTANCE, error.get("instance").asText());
        assertEquals(8, error.get("errors").size());
        var actualMessages = Set.of(
            error.get("errors").get(0).asText(),
            error.get("errors").get(1).asText(),
            error.get("errors").get(2).asText(),
            error.get("errors").get(3).asText(),
            error.get("errors").get(4).asText(),
            error.get("errors").get(5).asText(),
            error.get("errors").get(6).asText(),
            error.get("errors").get(7).asText()
        );
        var expectedMessages = Set.of(
                "Ticker cannot be blank",
                "Ticker must contain between 1 and 12 characters",
                "Ticker must contain only letters, numbers, dots or dashes",
                "Transaction type cannot be null",
                "Broker ID cannot be null",
                "Quantity must be a positive number",
                "Date cannot be in the future",
                "Subtotal must be at least 0.01"
        );
        assertEquals(expectedMessages, actualMessages);
    }
}
